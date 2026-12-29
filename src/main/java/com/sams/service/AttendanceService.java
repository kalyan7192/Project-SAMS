package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.dto.AttendanceEditForm;
import com.sams.dto.AttendanceMarkForm;
import com.sams.dto.AttendanceSummaryDto;
import com.sams.dto.CalendarDayDto;
import com.sams.dto.SubjectAttendanceSummaryDto;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.*;
import com.sams.model.embedded.AttendanceHistoryEntry;
import com.sams.model.enums.AttendanceSource;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.LeaveStatus;
import com.sams.model.enums.NotificationType;
import com.sams.model.enums.Role;
import com.sams.repository.*;
import com.sams.security.CustomUserDetails;
import com.sams.util.DateTimeUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final HolidayService holidayService;
    private final AttendanceCalculationService calculationService;
    private final LowAttendanceAlertService lowAttendanceAlertService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final AccessControlService accessControlService;
    private final MongoTemplate mongoTemplate;
    private final AppProperties appProperties;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             StudentRepository studentRepository,
                             SubjectRepository subjectRepository,
                             TeacherRepository teacherRepository,
                             LeaveRequestRepository leaveRequestRepository,
                             HolidayService holidayService,
                             AttendanceCalculationService calculationService,
                             LowAttendanceAlertService lowAttendanceAlertService,
                             NotificationService notificationService,
                             ActivityLogService activityLogService,
                             AccessControlService accessControlService,
                             MongoTemplate mongoTemplate,
                             AppProperties appProperties) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.holidayService = holidayService;
        this.calculationService = calculationService;
        this.lowAttendanceAlertService = lowAttendanceAlertService;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.accessControlService = accessControlService;
        this.mongoTemplate = mongoTemplate;
        this.appProperties = appProperties;
    }

    public Attendance getById(String id) {
        return attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found"));
    }

    public AttendanceMarkForm buildMarkForm(CustomUserDetails user, String classId, String subjectId,
                                            LocalDate date, int sessionNumber) {
        accessControlService.assertCanManageClassSubject(user, classId, subjectId);

        AttendanceMarkForm form = new AttendanceMarkForm();
        form.setClassId(classId);
        form.setSubjectId(subjectId);
        form.setDate(date);
        form.setSessionNumber(sessionNumber);

        List<Student> students = studentRepository.findByClassIdAndActiveTrueOrderByRollNumberAsc(classId);
        Map<String, Attendance> existingMap = attendanceRepository
                .findByClassIdAndSubjectIdAndDateAndSessionNumber(classId, subjectId, date, sessionNumber)
                .stream()
                .collect(Collectors.toMap(Attendance::getStudentId, Function.identity(), (a, b) -> a));

        List<LeaveRequest> approvedLeaves = leaveRequestRepository
                .findByStatusAndClassIdIn(LeaveStatus.APPROVED, List.of(classId));
        Map<String, List<LeaveRequest>> leavesByStudent = approvedLeaves.stream()
                .collect(Collectors.groupingBy(LeaveRequest::getStudentId));

        List<AttendanceMarkForm.AttendanceRowForm> rows = new ArrayList<>();
        for (Student s : students) {
            AttendanceMarkForm.AttendanceRowForm row = new AttendanceMarkForm.AttendanceRowForm();
            row.setStudentId(s.getId());
            row.setRollNumber(s.getRollNumber());
            row.setStudentName(s.getFullName());
            Attendance existing = existingMap.get(s.getId());
            if (existing != null) {
                row.setStatus(existing.getStatus());
                row.setRemarks(existing.getRemarks());
                row.setAlreadyMarked(true);
            } else {
                row.setStatus(AttendanceStatus.PRESENT);
            }
            boolean onLeave = calculationService.isDateCoveredByApprovedLeave(
                    date, subjectId, leavesByStudent.getOrDefault(s.getId(), List.of()));
            row.setApprovedLeave(onLeave);
            rows.add(row);
        }
        form.setRows(rows);
        return form;
    }

    public int saveBulkAttendance(CustomUserDetails user, AttendanceMarkForm form) {
        accessControlService.assertCanManageClassSubject(user, form.getClassId(), form.getSubjectId());

        if (holidayService.isHoliday(form.getDate())) {
            Holiday h = holidayService.getByDate(form.getDate());
            throw new BusinessRuleException("Cannot mark attendance on holiday: "
                    + (h != null ? h.getName() : form.getDate().toString()));
        }

        if (form.getRows() == null || form.getRows().isEmpty()) {
            throw new BusinessRuleException("No students found to record attendance.");
        }

        String teacherId = null;
        if (user.getRole() == Role.TEACHER) {
            teacherId = teacherRepository.findByUserId(user.getId()).map(Teacher::getId).orElse(null);
        }

        Instant now = Instant.now();
        int savedCount = 0;
        Set<String> touchedStudentIds = new LinkedHashSet<>();

        for (AttendanceMarkForm.AttendanceRowForm row : form.getRows()) {
            if (row.getStudentId() == null || row.getStatus() == null) {
                continue;
            }
            Optional<Attendance> existingOpt = attendanceRepository
                    .findByStudentIdAndClassIdAndSubjectIdAndDateAndSessionNumber(
                            row.getStudentId(), form.getClassId(), form.getSubjectId(),
                            form.getDate(), form.getSessionNumber());

            if (existingOpt.isPresent()) {
                Attendance existing = existingOpt.get();
                AttendanceStatus prev = existing.getStatus();
                boolean changed = prev != row.getStatus()
                        || !Objects.equals(blankToNull(existing.getRemarks()), blankToNull(row.getRemarks()));
                if (changed) {
                    existing.setStatus(row.getStatus());
                    existing.setRemarks(blankToNull(row.getRemarks()));
                    existing.setUpdatedByUserId(user.getId());
                    existing.setUpdatedByUsername(user.getUsername());
                    existing.addHistoryEntry(new AttendanceHistoryEntry(
                            prev, row.getStatus(), user.getId(), user.getUsername(), now,
                            "Bulk attendance update", AttendanceSource.BULK_EDIT
                    ));
                    attendanceRepository.save(existing);
                    savedCount++;
                    touchedStudentIds.add(row.getStudentId());
                }
            } else {
                Attendance att = new Attendance();
                att.setStudentId(row.getStudentId());
                att.setClassId(form.getClassId());
                att.setSubjectId(form.getSubjectId());
                att.setTeacherId(teacherId);
                att.setDate(form.getDate());
                att.setSessionNumber(form.getSessionNumber());
                att.setStatus(row.getStatus());
                att.setRemarks(blankToNull(row.getRemarks()));
                att.setSource(AttendanceSource.MANUAL);
                att.setMarkedByUserId(user.getId());
                att.setMarkedByUsername(user.getUsername());
                att.setMarkedAt(now);
                att.addHistoryEntry(new AttendanceHistoryEntry(
                        null, row.getStatus(), user.getId(), user.getUsername(), now,
                        "Initial attendance marked", AttendanceSource.MANUAL
                ));
                attendanceRepository.save(att);
                savedCount++;
                touchedStudentIds.add(row.getStudentId());
            }
        }

        activityLogService.log("ATTENDANCE_MARKED", "ATTENDANCE",
                form.getClassId() + ":" + form.getSubjectId() + ":" + form.getDate(),
                String.format("Saved %d attendance records for %s (Session %d)",
                        savedCount, form.getDate(), form.getSessionNumber()));

        for (String studentId : touchedStudentIds) {
            lowAttendanceAlertService.checkAndNotifyStudentSubject(studentId, form.getSubjectId());
        }
        return savedCount;
    }

    public Attendance editAttendance(String id, CustomUserDetails user, AttendanceEditForm form) {
        Attendance record = getById(id);
        accessControlService.assertCanManageClassSubject(user, record.getClassId(), record.getSubjectId());

        AttendanceStatus previous = record.getStatus();
        Instant now = Instant.now();
        record.setStatus(form.getStatus());
        record.setRemarks(blankToNull(form.getRemarks()));
        record.setUpdatedByUserId(user.getId());
        record.setUpdatedByUsername(user.getUsername());
        record.addHistoryEntry(new AttendanceHistoryEntry(
                previous, form.getStatus(), user.getId(), user.getUsername(), now,
                form.getReason().trim(), AttendanceSource.MANUAL
        ));
        Attendance saved = attendanceRepository.save(record);

        activityLogService.log("ATTENDANCE_EDITED", "ATTENDANCE", saved.getId(),
                String.format("Edited attendance on %s from %s to %s. Reason: %s",
                        saved.getDate(), previous, form.getStatus(), form.getReason().trim()));

        if (previous != form.getStatus()) {
            studentRepository.findById(saved.getStudentId()).ifPresent(student -> {
                String subjectName = subjectRepository.findById(saved.getSubjectId())
                        .map(Subject::getDisplayName).orElse("Subject");
                notificationService.create(student.getUserId(),
                        "Attendance Updated",
                        String.format("Your attendance for %s on %s (Session %d) was changed from %s to %s. Reason: %s",
                                subjectName, saved.getDate(), saved.getSessionNumber(),
                                previous, form.getStatus(), form.getReason().trim()),
                        NotificationType.ATTENDANCE_EDIT, "ATTENDANCE", saved.getId(), "/attendance/my");
            });
            lowAttendanceAlertService.checkAndNotifyStudentSubject(saved.getStudentId(), saved.getSubjectId());
        }
        return saved;
    }

    public Page<Attendance> filterRecords(CustomUserDetails user,
                                          String classId,
                                          String subjectId,
                                          String studentId,
                                          AttendanceStatus status,
                                          LocalDate startDate,
                                          LocalDate endDate,
                                          Pageable pageable) {
        List<Criteria> criteriaList = new ArrayList<>();

        if (user.getRole() == Role.STUDENT) {
            Student me = accessControlService.requireStudentProfile(user);
            criteriaList.add(Criteria.where("studentId").is(me.getId()));
        } else if (user.getRole() == Role.TEACHER) {
            Teacher teacher = accessControlService.requireTeacherProfile(user);
            Set<String> classIds = accessControlService.getAssignedClassIdsForTeacher(teacher);
            if (classIds.isEmpty()) {
                return Page.empty(pageable);
            }
            if (classId != null && !classId.isBlank()) {
                if (!classIds.contains(classId)) {
                    return Page.empty(pageable);
                }
                criteriaList.add(Criteria.where("classId").is(classId));
            } else {
                criteriaList.add(Criteria.where("classId").in(classIds));
            }
        } else if (classId != null && !classId.isBlank()) {
            criteriaList.add(Criteria.where("classId").is(classId));
        }

        if (subjectId != null && !subjectId.isBlank()) {
            criteriaList.add(Criteria.where("subjectId").is(subjectId));
        }
        if (studentId != null && !studentId.isBlank() && user.getRole() != Role.STUDENT) {
            criteriaList.add(Criteria.where("studentId").is(studentId));
        }
        if (status != null) {
            criteriaList.add(Criteria.where("status").is(status));
        }
        if (startDate != null && endDate != null) {
            criteriaList.add(Criteria.where("date").gte(startDate).lte(endDate));
        } else if (startDate != null) {
            criteriaList.add(Criteria.where("date").gte(startDate));
        } else if (endDate != null) {
            criteriaList.add(Criteria.where("date").lte(endDate));
        }

        Query countQuery = new Query();
        if (!criteriaList.isEmpty()) {
            countQuery.addCriteria(new Criteria().andOperator(criteriaList.toArray(new Criteria[0])));
        }
        long total = mongoTemplate.count(countQuery, Attendance.class);

        Query dataQuery = countQuery.with(pageable)
                .with(Sort.by(Sort.Order.desc("date"), Sort.Order.desc("sessionNumber"), Sort.Order.desc("markedAt")));
        List<Attendance> items = mongoTemplate.find(dataQuery, Attendance.class);
        return new PageImpl<>(items, pageable, total);
    }

    public AttendanceSummaryDto getStudentOverallSummary(String studentId) {
        List<Attendance> records = attendanceRepository.findByStudentIdOrderByDateDescSessionNumberDesc(studentId);
        List<LeaveRequest> approvedLeaves = leaveRequestRepository.findByStudentIdAndStatus(studentId, LeaveStatus.APPROVED);
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();
        return calculationService.calculateForStudent(records, approvedLeaves, holidays);
    }

    public List<SubjectAttendanceSummaryDto> getStudentSubjectSummaries(String studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        List<Subject> classSubjects = subjectRepository.findByClassIdsContainingAndActiveTrueOrderByCodeAsc(student.getClassId());
        List<Attendance> allRecords = attendanceRepository.findByStudentIdOrderByDateDescSessionNumberDesc(studentId);
        List<LeaveRequest> approvedLeaves = leaveRequestRepository.findByStudentIdAndStatus(studentId, LeaveStatus.APPROVED);
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();

        Map<String, List<Attendance>> bySubject = allRecords.stream()
                .filter(a -> a.getSubjectId() != null)
                .collect(Collectors.groupingBy(Attendance::getSubjectId));

        // Ensure subjects with recorded attendance are included even if removed from class mapping
        Map<String, Subject> subjectMap = new LinkedHashMap<>();
        for (Subject s : classSubjects) {
            subjectMap.put(s.getId(), s);
        }
        for (String subjectId : bySubject.keySet()) {
            subjectMap.computeIfAbsent(subjectId, id -> subjectRepository.findById(id).orElse(null));
        }

        List<SubjectAttendanceSummaryDto> results = new ArrayList<>();
        for (Map.Entry<String, Subject> entry : subjectMap.entrySet()) {
            if (entry.getValue() == null) continue;
            List<Attendance> recs = bySubject.getOrDefault(entry.getKey(), List.of());
            AttendanceSummaryDto summary = calculationService.calculateForStudent(recs, approvedLeaves, holidays);
            results.add(new SubjectAttendanceSummaryDto(
                    entry.getKey(), entry.getValue().getCode(), entry.getValue().getName(), summary));
        }
        return results;
    }

    public List<CalendarDayDto> buildMonthlyCalendar(CustomUserDetails user, YearMonth yearMonth, String filterClassId) {
        LocalDate firstOfMonth = yearMonth.atDay(1);
        LocalDate lastOfMonth = yearMonth.atEndOfMonth();
        LocalDate today = DateTimeUtil.today(appProperties.getAttendance().getTimezone());

        Map<LocalDate, Holiday> holidayMap = holidayService.findBetween(firstOfMonth, lastOfMonth).stream()
                .collect(Collectors.toMap(Holiday::getDate, Function.identity(), (a, b) -> a));

        List<Attendance> records;
        List<LeaveRequest> studentApprovedLeaves = List.of();
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        if (user.getRole() == Role.STUDENT) {
            Student me = accessControlService.requireStudentProfile(user);
            records = attendanceRepository.findByStudentIdAndDateBetweenOrderByDateAscSessionNumberAsc(
                    me.getId(), firstOfMonth, lastOfMonth);
            studentApprovedLeaves = leaveRequestRepository.findByStudentIdAndStatus(me.getId(), LeaveStatus.APPROVED);
        } else if (user.getRole() == Role.TEACHER) {
            Teacher teacher = accessControlService.requireTeacherProfile(user);
            Set<String> classIds = accessControlService.getAssignedClassIdsForTeacher(teacher);
            if (filterClassId != null && !filterClassId.isBlank() && classIds.contains(filterClassId)) {
                records = attendanceRepository.findByClassIdAndDateBetweenOrderByDateAsc(
                        filterClassId, firstOfMonth, lastOfMonth);
            } else {
                records = attendanceRepository.findByDateBetween(firstOfMonth, lastOfMonth).stream()
                        .filter(a -> classIds.contains(a.getClassId()))
                        .toList();
            }
        } else {
            if (filterClassId != null && !filterClassId.isBlank()) {
                records = attendanceRepository.findByClassIdAndDateBetweenOrderByDateAsc(
                        filterClassId, firstOfMonth, lastOfMonth);
            } else {
                records = attendanceRepository.findByDateBetween(firstOfMonth, lastOfMonth);
            }
        }

        Map<LocalDate, List<Attendance>> byDate = records.stream()
                .collect(Collectors.groupingBy(Attendance::getDate));

        // Pad start to Monday (1) ... Sunday (7)
        int startDow = firstOfMonth.getDayOfWeek().getValue();
        LocalDate gridStart = firstOfMonth.minusDays(startDow - 1L);
        int totalCells = ((startDow - 1 + yearMonth.lengthOfMonth() + 6) / 7) * 7;

        List<CalendarDayDto> cells = new ArrayList<>();
        for (int i = 0; i < totalCells; i++) {
            LocalDate date = gridStart.plusDays(i);
            CalendarDayDto dto = new CalendarDayDto();
            dto.setDate(date);
            dto.setDayOfMonth(date.getDayOfMonth());
            dto.setCurrentMonth(date.getMonth() == yearMonth.getMonth());
            dto.setToday(date.equals(today));
            dto.setWeekend(date.getDayOfWeek() == DayOfWeek.SUNDAY);

            Holiday holiday = holidayMap.get(date);
            if (holiday != null) {
                dto.setHoliday(true);
                dto.setHolidayName(holiday.getName());
                dto.setBadgeType("HOLIDAY");
                dto.getDetails().add("Holiday: " + holiday.getName());
            } else {
                boolean isLeave = user.getRole() == Role.STUDENT && studentApprovedLeaves.stream()
                        .anyMatch(l -> l.covers(date, l.getSubjectId()));
                if (isLeave) {
                    dto.setApprovedLeave(true);
                    dto.setBadgeType("LEAVE");
                    dto.getDetails().add("Approved Leave");
                }

                List<Attendance> dayRecs = byDate.getOrDefault(date, List.of());
                long p = dayRecs.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
                long l = dayRecs.stream().filter(a -> a.getStatus() == AttendanceStatus.LATE).count();
                long ab = dayRecs.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
                dto.setPresentCount(p);
                dto.setLateCount(l);
                dto.setAbsentCount(ab);

                if (user.getRole() == Role.STUDENT) {
                    for (Attendance a : dayRecs) {
                        Subject s = subjectMap.get(a.getSubjectId());
                        String label = s != null ? s.getCode() : "Session";
                        dto.getDetails().add(label + " (S" + a.getSessionNumber() + "): " + a.getStatus().getDisplayName());
                    }
                } else if (!dayRecs.isEmpty()) {
                    dto.getDetails().add("P:" + p + " L:" + l + " A:" + ab);
                }

                if (!isLeave) {
                    if (p + l + ab == 0) {
                        dto.setBadgeType("NONE");
                    } else if (ab == 0 && l == 0) {
                        dto.setBadgeType("PRESENT");
                    } else if (p == 0 && ab == 0) {
                        dto.setBadgeType("LATE");
                    } else if (p == 0 && l == 0) {
                        dto.setBadgeType("ABSENT");
                    } else {
                        dto.setBadgeType("MIXED");
                    }
                }
            }
            cells.add(dto);
        }
        return cells;
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
