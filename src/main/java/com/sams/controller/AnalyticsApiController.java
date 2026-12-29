package com.sams.controller;

import com.sams.dto.DashboardStatsDto;
import com.sams.dto.SubjectAttendanceSummaryDto;
import com.sams.model.QrSession;
import com.sams.model.Student;
import com.sams.model.Subject;
import com.sams.model.Teacher;
import com.sams.repository.StudentRepository;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.*;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class AnalyticsApiController {

    private final AnalyticsService analyticsService;
    private final AccessControlService accessControlService;
    private final AttendanceService attendanceService;
    private final NotificationService notificationService;
    private final QrSessionService qrSessionService;
    private final StudentRepository studentRepository;

    public AnalyticsApiController(AnalyticsService analyticsService,
                                  AccessControlService accessControlService,
                                  AttendanceService attendanceService,
                                  NotificationService notificationService,
                                  QrSessionService qrSessionService,
                                  StudentRepository studentRepository) {
        this.analyticsService = analyticsService;
        this.accessControlService = accessControlService;
        this.attendanceService = attendanceService;
        this.notificationService = notificationService;
        this.qrSessionService = qrSessionService;
        this.studentRepository = studentRepository;
    }

    @GetMapping("/analytics/admin")
    public DashboardStatsDto adminStats(@RequestParam(defaultValue = "14") int days) {
        return analyticsService.getAdminStats(days);
    }

    @GetMapping("/analytics/teacher")
    public DashboardStatsDto teacherStats(@RequestParam(defaultValue = "14") int days) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Teacher teacher = accessControlService.requireTeacherProfile(user);
        Set<String> classIds = accessControlService.getAssignedClassIdsForTeacher(teacher);
        Set<String> subjectIds = accessControlService.getAssignedSubjectIdsForTeacher(teacher);
        return analyticsService.getTeacherStats(teacher, classIds, subjectIds, days);
    }

    @GetMapping("/analytics/student")
    public List<SubjectAttendanceSummaryDto> studentStats() {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Student student = accessControlService.requireStudentProfile(user);
        return attendanceService.getStudentSubjectSummaries(student.getId());
    }

    @GetMapping("/notifications/unread-count")
    public Map<String, Long> unreadCount() {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        return Map.of("count", notificationService.getUnreadCount(user.getId()));
    }

    @GetMapping("/classes/{classId}/subjects")
    public List<Map<String, String>> subjectsForClass(@PathVariable String classId) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        List<Subject> subjects = accessControlService.getAccessibleSubjects(user, classId);
        return subjects.stream()
                .map(s -> Map.of("id", s.getId(), "code", s.getCode(), "name", s.getName()))
                .toList();
    }

    @GetMapping("/qr/sessions/{id}/status")
    public Map<String, Object> qrSessionStatus(@PathVariable String id) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        QrSession session = qrSessionService.getByIdAuthorized(user, id);
        List<Map<String, String>> scanned = session.getScannedStudentIds().isEmpty()
                ? List.of()
                : studentRepository.findAllById(session.getScannedStudentIds()).stream()
                        .map(s -> Map.of("rollNumber", s.getRollNumber(), "name", s.getFullName()))
                        .toList();
        return Map.of(
                "active", session.isCurrentlyOpen(Instant.now()),
                "scanCount", session.getScanCount(),
                "scannedStudents", scanned,
                "expiresAt", session.getExpiresAt().toString()
        );
    }
}
