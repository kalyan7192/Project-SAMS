package com.sams.controller;

import com.sams.repository.*;
import com.sams.service.LowAttendanceAlertService;
import com.sams.service.SeedDataService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/settings")
public class AdminSeedController {

    private final SeedDataService seedDataService;
    private final LowAttendanceAlertService lowAttendanceAlertService;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final AttendanceRepository attendanceRepository;
    private final TimetableRepository timetableRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final HolidayRepository holidayRepository;
    private final QrSessionRepository qrSessionRepository;
    private final ActivityLogRepository activityLogRepository;
    private final NotificationRepository notificationRepository;

    public AdminSeedController(SeedDataService seedDataService,
                               LowAttendanceAlertService lowAttendanceAlertService,
                               UserRepository userRepository,
                               StudentRepository studentRepository,
                               TeacherRepository teacherRepository,
                               ClassRoomRepository classRoomRepository,
                               SubjectRepository subjectRepository,
                               AttendanceRepository attendanceRepository,
                               TimetableRepository timetableRepository,
                               LeaveRequestRepository leaveRequestRepository,
                               HolidayRepository holidayRepository,
                               QrSessionRepository qrSessionRepository,
                               ActivityLogRepository activityLogRepository,
                               NotificationRepository notificationRepository) {
        this.seedDataService = seedDataService;
        this.lowAttendanceAlertService = lowAttendanceAlertService;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.attendanceRepository = attendanceRepository;
        this.timetableRepository = timetableRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.holidayRepository = holidayRepository;
        this.qrSessionRepository = qrSessionRepository;
        this.activityLogRepository = activityLogRepository;
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public String settings(Model model) {
        model.addAttribute("usersCount", userRepository.count());
        model.addAttribute("studentsCount", studentRepository.count());
        model.addAttribute("teachersCount", teacherRepository.count());
        model.addAttribute("classesCount", classRoomRepository.count());
        model.addAttribute("subjectsCount", subjectRepository.count());
        model.addAttribute("attendanceCount", attendanceRepository.count());
        model.addAttribute("timetablesCount", timetableRepository.count());
        model.addAttribute("leavesCount", leaveRequestRepository.count());
        model.addAttribute("holidaysCount", holidayRepository.count());
        model.addAttribute("qrCount", qrSessionRepository.count());
        model.addAttribute("logsCount", activityLogRepository.count());
        model.addAttribute("notificationsCount", notificationRepository.count());
        model.addAttribute("canSeed", studentRepository.count() == 0 && classRoomRepository.count() == 0 && teacherRepository.count() == 0);
        model.addAttribute("pageTitle", "System Settings & MongoDB Status");
        return "admin/settings";
    }

    @PostMapping("/seed")
    public String loadSeed(@RequestParam String demoPassword, RedirectAttributes redirectAttributes) {
        if (demoPassword == null || demoPassword.trim().length() < 8) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Please enter a password of at least 8 characters for the optional demo accounts.");
            return "redirect:/admin/settings";
        }
        SeedDataService.SeedResult result = seedDataService.loadSampleData(demoPassword.trim());
        if (result.classes() > 0) {
            redirectAttributes.addFlashAttribute("successMessage",
                    result.message() + String.format(" Created %d classes, %d subjects, %d teachers, %d students, %d attendance records.",
                            result.classes(), result.subjects(), result.teachers(), result.students(), result.attendanceRecords()));
        } else {
            redirectAttributes.addFlashAttribute("infoMessage", result.message());
        }
        return "redirect:/admin/settings";
    }

    @PostMapping("/scan-alerts")
    public String scanAlerts(RedirectAttributes redirectAttributes) {
        int sent = lowAttendanceAlertService.scanAndSendAlerts(null);
        redirectAttributes.addFlashAttribute("successMessage",
                "Low attendance scan complete. " + sent + " notification(s) created.");
        return "redirect:/admin/settings";
    }
}
