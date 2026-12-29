package com.sams.service;

import com.sams.dto.AttendanceSummaryDto;
import com.sams.dto.LowAttendanceAlertDto;
import com.sams.model.*;
import com.sams.model.enums.LeaveStatus;
import com.sams.model.enums.NotificationType;
import com.sams.repository.*;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class LowAttendanceAlertService {

    private static final Duration ALERT_COOLDOWN = Duration.ofHours(20);

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final HolidayService holidayService;
    private final AttendanceCalculationService calculationService;
    private final NotificationService notificationService;

    public LowAttendanceAlertService(AttendanceRepository attendanceRepository,
                                     StudentRepository studentRepository,
                                     ClassRoomRepository classRoomRepository,
                                     SubjectRepository subjectRepository,
                                     LeaveRequestRepository leaveRequestRepository,
                                     HolidayService holidayService,
                                     AttendanceCalculationService calculationService,
                                     NotificationService notificationService) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.holidayService = holidayService;
        this.calculationService = calculationService;
        this.notificationService = notificationService;
    }

    public void checkAndNotifyStudentSubject(String studentId, String subjectId) {
        Student student = studentRepository.findById(studentId).orElse(null);
        if (student == null || !student.isActive()) {
            return;
        }
        Subject subject = subjectRepository.findById(subjectId).orElse(null);
        if (subject == null) {
            return;
        }
        List<Attendance> records = attendanceRepository.findByStudentIdAndSubjectIdOrderByDateDescSessionNumberDesc(studentId, subjectId);
        List<LeaveRequest> approvedLeaves = leaveRequestRepository.findByStudentIdAndStatus(studentId, LeaveStatus.APPROVED);
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();

        AttendanceSummaryDto summary = calculationService.calculateForStudent(records, approvedLeaves, holidays);
        if (summary.isHasConductedSessions() && summary.isLowAttendance()) {
            String refId = studentId + ":" + subjectId;
            String title = "Low Attendance Alert: " + subject.getCode();
            String msg = String.format(
                    "Your attendance in %s (%s) is %.1f%% (%d/%d sessions), which is below the required %.1f%% threshold.",
                    subject.getName(), subject.getCode(),
                    summary.getPercentage(), summary.getAttendedCount(), summary.getConductedSessions(),
                    calculationService.getLowThreshold()
            );
            notificationService.createIfNotRecentlySent(
                    student.getUserId(), title, msg,
                    NotificationType.LOW_ATTENDANCE, "SUBJECT_ATTENDANCE", refId,
                    "/attendance/my", ALERT_COOLDOWN
            );
        }
    }

    public List<LowAttendanceAlertDto> findLowAttendanceAlerts(Collection<String> restrictedClassIds) {
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();
        List<Student> students = (restrictedClassIds == null)
                ? studentRepository.findAll().stream().filter(Student::isActive).toList()
                : (restrictedClassIds.isEmpty() ? List.of()
                : studentRepository.findByClassIdInAndActiveTrueOrderByRollNumberAsc(restrictedClassIds));

        if (students.isEmpty()) {
            return List.of();
        }

        Map<String, ClassRoom> classMap = classRoomRepository.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        List<Attendance> allRecords = (restrictedClassIds == null)
                ? attendanceRepository.findAll()
                : attendanceRepository.findByClassIdIn(restrictedClassIds);

        Map<String, List<Attendance>> byStudentAndSubject = allRecords.stream()
                .filter(a -> a.getStudentId() != null && a.getSubjectId() != null)
                .collect(Collectors.groupingBy(a -> a.getStudentId() + "::" + a.getSubjectId()));

        Map<String, List<LeaveRequest>> approvedLeavesByStudent = leaveRequestRepository
                .findAll().stream()
                .filter(l -> l.getStatus() == LeaveStatus.APPROVED)
                .collect(Collectors.groupingBy(LeaveRequest::getStudentId));

        List<LowAttendanceAlertDto> alerts = new ArrayList<>();
        for (Student student : students) {
            List<LeaveRequest> leaves = approvedLeavesByStudent.getOrDefault(student.getId(), List.of());
            for (Map.Entry<String, Subject> subEntry : subjectMap.entrySet()) {
                String key = student.getId() + "::" + subEntry.getKey();
                List<Attendance> recs = byStudentAndSubject.get(key);
                if (recs == null || recs.isEmpty()) {
                    continue;
                }
                AttendanceSummaryDto summary = calculationService.calculateForStudent(recs, leaves, holidays);
                if (summary.isHasConductedSessions() && summary.isLowAttendance()) {
                    LowAttendanceAlertDto dto = new LowAttendanceAlertDto();
                    dto.setStudentId(student.getId());
                    dto.setRollNumber(student.getRollNumber());
                    dto.setStudentName(student.getFullName());
                    dto.setStudentEmail(student.getEmail());
                    dto.setStudentUserId(student.getUserId());
                    dto.setClassId(student.getClassId());
                    ClassRoom c = classMap.get(student.getClassId());
                    dto.setClassName(c != null ? c.getDisplayName() : "-");
                    dto.setSubjectId(subEntry.getKey());
                    dto.setSubjectCode(subEntry.getValue().getCode());
                    dto.setSubjectName(subEntry.getValue().getName());
                    dto.setAttended(summary.getAttendedCount());
                    dto.setConducted(summary.getConductedSessions());
                    dto.setPercentage(summary.getPercentage());
                    alerts.add(dto);
                }
            }
        }
        alerts.sort(Comparator.comparingDouble(LowAttendanceAlertDto::getPercentage)
                .thenComparing(LowAttendanceAlertDto::getRollNumber));
        return alerts;
    }

    public int scanAndSendAlerts(Collection<String> restrictedClassIds) {
        List<LowAttendanceAlertDto> alerts = findLowAttendanceAlerts(restrictedClassIds);
        int sent = 0;
        for (LowAttendanceAlertDto alert : alerts) {
            String refId = alert.getStudentId() + ":" + alert.getSubjectId();
            String title = "Low Attendance Alert: " + alert.getSubjectCode();
            String msg = String.format(
                    "Attendance warning for %s (%s): %.1f%% (%d/%d sessions) is below %.1f%%.",
                    alert.getSubjectName(), alert.getSubjectCode(),
                    alert.getPercentage(), alert.getAttended(), alert.getConducted(),
                    calculationService.getLowThreshold()
            );
            Notification n = notificationService.createIfNotRecentlySent(
                    alert.getStudentUserId(), title, msg,
                    NotificationType.LOW_ATTENDANCE, "SUBJECT_ATTENDANCE", refId,
                    "/attendance/my", Duration.ofHours(1)
            );
            if (n != null) {
                sent++;
            }
        }
        return sent;
    }
}
