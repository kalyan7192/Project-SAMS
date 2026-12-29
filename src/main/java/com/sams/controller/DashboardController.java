package com.sams.controller;

import com.sams.config.AppProperties;
import com.sams.dto.AttendanceSummaryDto;
import com.sams.dto.ChangePasswordForm;
import com.sams.dto.DashboardStatsDto;
import com.sams.dto.SubjectAttendanceSummaryDto;
import com.sams.model.*;
import com.sams.model.enums.LeaveStatus;
import com.sams.model.enums.Role;
import com.sams.repository.*;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.*;
import com.sams.util.DateTimeUtil;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    private final AnalyticsService analyticsService;
    private final AccessControlService accessControlService;
    private final AttendanceService attendanceService;
    private final TimetableService timetableService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;
    private final LowAttendanceAlertService lowAttendanceAlertService;
    private final AttendanceRepository attendanceRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public DashboardController(AnalyticsService analyticsService,
                               AccessControlService accessControlService,
                               AttendanceService attendanceService,
                               TimetableService timetableService,
                               ActivityLogService activityLogService,
                               NotificationService notificationService,
                               LowAttendanceAlertService lowAttendanceAlertService,
                               AttendanceRepository attendanceRepository,
                               ClassRoomRepository classRoomRepository,
                               SubjectRepository subjectRepository,
                               LeaveRequestRepository leaveRequestRepository,
                               UserRepository userRepository,
                               PasswordEncoder passwordEncoder,
                               AppProperties appProperties) {
        this.analyticsService = analyticsService;
        this.accessControlService = accessControlService;
        this.attendanceService = attendanceService;
        this.timetableService = timetableService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
        this.lowAttendanceAlertService = lowAttendanceAlertService;
        this.attendanceRepository = attendanceRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @GetMapping("/dashboard")
    public String routeDashboard() {
        Role role = SecurityUtils.getCurrentRole();
        if (role == Role.ADMIN) return "redirect:/admin/dashboard";
        if (role == Role.TEACHER) return "redirect:/teacher/dashboard";
        if (role == Role.STUDENT) return "redirect:/student/dashboard";
        return "redirect:/login";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        DashboardStatsDto stats = analyticsService.getAdminStats(14);
        model.addAttribute("stats", stats);
        model.addAttribute("recentLogs", activityLogService.getRecentLogs());
        model.addAttribute("lowAlerts", lowAttendanceAlertService.findLowAttendanceAlerts(null).stream().limit(8).toList());
        model.addAttribute("recentNotifications", notificationService.getRecentForUser(user.getId()));
        model.addAttribute("pageTitle", "Admin Dashboard");
        return "dashboard/admin";
    }

    @GetMapping("/teacher/dashboard")
    public String teacherDashboard(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Teacher teacher = accessControlService.requireTeacherProfile(user);
        Set<String> classIds = accessControlService.getAssignedClassIdsForTeacher(teacher);
        Set<String> subjectIds = accessControlService.getAssignedSubjectIdsForTeacher(teacher);

        DashboardStatsDto stats = analyticsService.getTeacherStats(teacher, classIds, subjectIds, 14);
        LocalDate today = DateTimeUtil.today(appProperties.getAttendance().getTimezone());
        DayOfWeek dow = today.getDayOfWeek();

        Map<String, ClassRoom> classMap = classRoomRepository.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("teacher", teacher);
        model.addAttribute("stats", stats);
        model.addAttribute("todayDate", today);
        model.addAttribute("todaySlots", timetableService.findForTeacherOnDay(teacher.getId(), dow));
        model.addAttribute("classMap", classMap);
        model.addAttribute("subjectMap", subjectMap);
        model.addAttribute("lowAlerts", lowAttendanceAlertService.findLowAttendanceAlerts(classIds).stream().limit(8).toList());
        model.addAttribute("recentNotifications", notificationService.getRecentForUser(user.getId()));
        model.addAttribute("pageTitle", "Teacher Dashboard");
        return "dashboard/teacher";
    }

    @GetMapping("/student/dashboard")
    public String studentDashboard(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Student student = accessControlService.requireStudentProfile(user);
        ClassRoom classRoom = classRoomRepository.findById(student.getClassId()).orElse(null);

        AttendanceSummaryDto overall = attendanceService.getStudentOverallSummary(student.getId());
        List<SubjectAttendanceSummaryDto> subjectSummaries = attendanceService.getStudentSubjectSummaries(student.getId());
        LocalDate today = DateTimeUtil.today(appProperties.getAttendance().getTimezone());

        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("student", student);
        model.addAttribute("classRoom", classRoom);
        model.addAttribute("overall", overall);
        model.addAttribute("subjectSummaries", subjectSummaries);
        model.addAttribute("todayDate", today);
        model.addAttribute("todaySlots", timetableService.findForClassOnDay(student.getClassId(), today.getDayOfWeek()));
        model.addAttribute("recentAttendance", attendanceRepository.findByStudentIdOrderByDateDescSessionNumberDesc(student.getId())
                .stream().limit(8).toList());
        model.addAttribute("pendingLeavesCount", leaveRequestRepository.countByStudentIdAndStatus(student.getId(), LeaveStatus.PENDING));
        model.addAttribute("subjectMap", subjectMap);
        model.addAttribute("recentNotifications", notificationService.getRecentForUser(user.getId()));
        model.addAttribute("pageTitle", "Student Dashboard");
        return "dashboard/student";
    }

    @GetMapping("/profile")
    public String profilePage(Model model) {
        CustomUserDetails userDetails = SecurityUtils.getCurrentUser().orElseThrow();
        User user = userRepository.findById(userDetails.getId()).orElseThrow();
        model.addAttribute("userEntity", user);
        model.addAttribute("passwordForm", new ChangePasswordForm());
        if (user.getRole() == Role.STUDENT) {
            model.addAttribute("studentProfile", accessControlService.requireStudentProfile(userDetails));
        } else if (user.getRole() == Role.TEACHER) {
            model.addAttribute("teacherProfile", accessControlService.requireTeacherProfile(userDetails));
        }
        model.addAttribute("pageTitle", "My Profile");
        return "profile/index";
    }

    @PostMapping("/profile/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") ChangePasswordForm form,
                                 BindingResult result,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        CustomUserDetails userDetails = SecurityUtils.getCurrentUser().orElseThrow();
        User user = userRepository.findById(userDetails.getId()).orElseThrow();

        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            result.rejectValue("currentPassword", "invalid", "Current password is incorrect");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "New passwords do not match");
        }
        if (result.hasErrors()) {
            model.addAttribute("userEntity", user);
            model.addAttribute("pageTitle", "My Profile");
            return "profile/index";
        }
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        userRepository.save(user);
        activityLogService.log("PASSWORD_CHANGED", "USER", user.getId(), "User changed account password");
        redirectAttributes.addFlashAttribute("successMessage", "Password updated successfully.");
        return "redirect:/profile";
    }
}
