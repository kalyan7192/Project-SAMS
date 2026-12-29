package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.dto.AttendanceSummaryDto;
import com.sams.dto.DashboardStatsDto;
import com.sams.model.*;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.LeaveStatus;
import com.sams.repository.*;
import com.sams.util.DateTimeUtil;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private static final DateTimeFormatter SHORT_LABEL = DateTimeFormatter.ofPattern("dd MMM");

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final QrSessionRepository qrSessionRepository;
    private final HolidayService holidayService;
    private final AttendanceCalculationService calculationService;
    private final LowAttendanceAlertService lowAttendanceAlertService;
    private final AppProperties appProperties;

    public AnalyticsService(StudentRepository studentRepository,
                            TeacherRepository teacherRepository,
                            ClassRoomRepository classRoomRepository,
                            SubjectRepository subjectRepository,
                            AttendanceRepository attendanceRepository,
                            LeaveRequestRepository leaveRequestRepository,
                            QrSessionRepository qrSessionRepository,
                            HolidayService holidayService,
                            AttendanceCalculationService calculationService,
                            LowAttendanceAlertService lowAttendanceAlertService,
                            AppProperties appProperties) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.qrSessionRepository = qrSessionRepository;
        this.holidayService = holidayService;
        this.calculationService = calculationService;
        this.lowAttendanceAlertService = lowAttendanceAlertService;
        this.appProperties = appProperties;
    }

    public DashboardStatsDto getAdminStats(int trendDays) {
        LocalDate today = DateTimeUtil.today(appProperties.getAttendance().getTimezone());
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();
        List<LeaveRequest> approvedLeaves = leaveRequestRepository.findAll().stream()
                .filter(l -> l.getStatus() == LeaveStatus.APPROVED).toList();
        List<Attendance> allAttendance = attendanceRepository.findAll();
        List<ClassRoom> activeClasses = classRoomRepository.findByActiveTrueOrderByNameAscSectionAsc();

        DashboardStatsDto dto = new DashboardStatsDto();
        dto.setTotalStudents(studentRepository.countByActiveTrue());
        dto.setTotalTeachers(teacherRepository.countByActiveTrue());
        dto.setTotalClasses(activeClasses.size());
        dto.setTotalSubjects(subjectRepository.countByActiveTrue());
        dto.setPendingLeaves(leaveRequestRepository.countByStatus(LeaveStatus.PENDING));
        dto.setActiveQrSessions(qrSessionRepository.countByActiveTrueAndExpiresAtAfter(Instant.now()));
        dto.setLowAttendanceCount(lowAttendanceAlertService.findLowAttendanceAlerts(null).size());
        dto.setLowThreshold(calculationService.getLowThreshold());

        populateTodayAndOverall(dto, allAttendance, approvedLeaves, holidays, today);
        dto.setTrendPoints(buildTrendPoints(allAttendance, approvedLeaves, holidays, today, trendDays));
        dto.setClassMetrics(buildClassMetrics(activeClasses, allAttendance, approvedLeaves, holidays));
        return dto;
    }

    public DashboardStatsDto getTeacherStats(Teacher teacher, Set<String> classIds, Set<String> subjectIds, int trendDays) {
        LocalDate today = DateTimeUtil.today(appProperties.getAttendance().getTimezone());
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();

        DashboardStatsDto dto = new DashboardStatsDto();
        dto.setLowThreshold(calculationService.getLowThreshold());
        dto.setTotalClasses(classIds.size());
        dto.setTotalSubjects(subjectIds.size());
        dto.setActiveQrSessions(qrSessionRepository.countByTeacherIdAndActiveTrueAndExpiresAtAfter(
                teacher.getId(), Instant.now()));

        if (classIds.isEmpty()) {
            return dto;
        }

        List<ClassRoom> classes = classRoomRepository.findByIdInAndActiveTrueOrderByNameAscSectionAsc(classIds);
        List<Attendance> scopedAttendance = attendanceRepository.findByClassIdIn(classIds);
        List<LeaveRequest> approvedLeaves = leaveRequestRepository
                .findByStatusAndClassIdIn(LeaveStatus.APPROVED, classIds);

        dto.setTotalStudents(studentRepository.findByClassIdInAndActiveTrueOrderByRollNumberAsc(classIds).size());
        dto.setPendingLeaves(leaveRequestRepository.countByClassIdInAndStatus(classIds, LeaveStatus.PENDING));
        dto.setLowAttendanceCount(lowAttendanceAlertService.findLowAttendanceAlerts(classIds).size());

        populateTodayAndOverall(dto, scopedAttendance, approvedLeaves, holidays, today);
        dto.setTrendPoints(buildTrendPoints(scopedAttendance, approvedLeaves, holidays, today, trendDays));
        dto.setClassMetrics(buildClassMetrics(classes, scopedAttendance, approvedLeaves, holidays));
        return dto;
    }

    private void populateTodayAndOverall(DashboardStatsDto dto,
                                         List<Attendance> attendanceList,
                                         List<LeaveRequest> approvedLeaves,
                                         Set<LocalDate> holidays,
                                         LocalDate today) {
        long p = 0, l = 0, a = 0;
        for (Attendance rec : attendanceList) {
            if (today.equals(rec.getDate())) {
                if (rec.getStatus() == AttendanceStatus.PRESENT) p++;
                else if (rec.getStatus() == AttendanceStatus.LATE) l++;
                else if (rec.getStatus() == AttendanceStatus.ABSENT) a++;
            }
        }
        dto.setTodayPresent(p);
        dto.setTodayLate(l);
        dto.setTodayAbsent(a);
        dto.setTodayTotal(p + l + a);

        AttendanceSummaryDto overall = calculationService.calculateAggregate(attendanceList, approvedLeaves, holidays);
        dto.setOverallAttendancePercent(overall.getPercentage());
    }

    private List<DashboardStatsDto.DailyTrendPoint> buildTrendPoints(List<Attendance> attendanceList,
                                                                     List<LeaveRequest> approvedLeaves,
                                                                     Set<LocalDate> holidays,
                                                                     LocalDate today,
                                                                     int days) {
        int safeDays = Math.max(7, Math.min(days, 60));
        LocalDate start = today.minusDays(safeDays - 1L);
        Map<LocalDate, List<Attendance>> byDate = attendanceList.stream()
                .filter(a -> a.getDate() != null && !a.getDate().isBefore(start) && !a.getDate().isAfter(today))
                .collect(Collectors.groupingBy(Attendance::getDate));

        List<DashboardStatsDto.DailyTrendPoint> points = new ArrayList<>();
        for (int i = 0; i < safeDays; i++) {
            LocalDate d = start.plusDays(i);
            List<Attendance> dayList = byDate.getOrDefault(d, List.of());
            AttendanceSummaryDto sum = calculationService.calculateAggregate(dayList, approvedLeaves, holidays);
            points.add(new DashboardStatsDto.DailyTrendPoint(
                    SHORT_LABEL.format(d),
                    d.toString(),
                    sum.getPresentCount(),
                    sum.getLateCount(),
                    sum.getAbsentCount(),
                    sum.getPercentage()
            ));
        }
        return points;
    }

    private List<DashboardStatsDto.ClassAttendanceMetric> buildClassMetrics(List<ClassRoom> classes,
                                                                            List<Attendance> attendanceList,
                                                                            List<LeaveRequest> approvedLeaves,
                                                                            Set<LocalDate> holidays) {
        Map<String, List<Attendance>> byClass = attendanceList.stream()
                .filter(a -> a.getClassId() != null)
                .collect(Collectors.groupingBy(Attendance::getClassId));

        List<DashboardStatsDto.ClassAttendanceMetric> metrics = new ArrayList<>();
        for (ClassRoom c : classes) {
            List<Attendance> recs = byClass.getOrDefault(c.getId(), List.of());
            AttendanceSummaryDto sum = calculationService.calculateAggregate(recs, approvedLeaves, holidays);
            metrics.add(new DashboardStatsDto.ClassAttendanceMetric(
                    c.getId(),
                    c.getName() + " - " + c.getSection(),
                    sum.getPercentage(),
                    sum.getAttendedCount(),
                    sum.getConductedSessions()
            ));
        }
        return metrics;
    }
}
