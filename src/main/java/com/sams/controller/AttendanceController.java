package com.sams.controller;

import com.sams.config.AppProperties;
import com.sams.dto.AttendanceEditForm;
import com.sams.dto.AttendanceMarkForm;
import com.sams.dto.CalendarDayDto;
import com.sams.exception.BusinessRuleException;
import com.sams.model.*;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.Role;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.StudentRepository;
import com.sams.repository.SubjectRepository;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.*;
import com.sams.util.DateTimeUtil;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AccessControlService accessControlService;
    private final LowAttendanceAlertService lowAttendanceAlertService;
    private final HolidayService holidayService;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final StudentRepository studentRepository;
    private final AppProperties appProperties;

    public AttendanceController(AttendanceService attendanceService,
                                AccessControlService accessControlService,
                                LowAttendanceAlertService lowAttendanceAlertService,
                                HolidayService holidayService,
                                ClassRoomRepository classRoomRepository,
                                SubjectRepository subjectRepository,
                                StudentRepository studentRepository,
                                AppProperties appProperties) {
        this.attendanceService = attendanceService;
        this.accessControlService = accessControlService;
        this.lowAttendanceAlertService = lowAttendanceAlertService;
        this.holidayService = holidayService;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.studentRepository = studentRepository;
        this.appProperties = appProperties;
    }

    @GetMapping("/mark")
    public String markPage(@RequestParam(required = false) String classId,
                           @RequestParam(required = false) String subjectId,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           @RequestParam(defaultValue = "1") int sessionNumber,
                           Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        LocalDate effectiveDate = date != null ? date : DateTimeUtil.today(appProperties.getAttendance().getTimezone());
        List<ClassRoom> classes = accessControlService.getAccessibleClasses(user);
        List<Subject> subjects = (classId != null && !classId.isBlank())
                ? accessControlService.getAccessibleSubjects(user, classId)
                : accessControlService.getAccessibleSubjects(user, null);

        model.addAttribute("classes", classes);
        model.addAttribute("subjects", subjects);
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("selectedDate", effectiveDate);
        model.addAttribute("selectedSessionNumber", sessionNumber);
        model.addAttribute("isHoliday", holidayService.isHoliday(effectiveDate));
        model.addAttribute("holiday", holidayService.getByDate(effectiveDate));
        model.addAttribute("statuses", AttendanceStatus.values());

        if (classId != null && !classId.isBlank() && subjectId != null && !subjectId.isBlank()) {
            AttendanceMarkForm markForm = attendanceService.buildMarkForm(user, classId, subjectId, effectiveDate, sessionNumber);
            model.addAttribute("markForm", markForm);
        }
        model.addAttribute("pageTitle", "Mark Daily Attendance");
        return "attendance/mark";
    }

    @PostMapping("/mark")
    public String saveMark(@Valid @ModelAttribute("markForm") AttendanceMarkForm form,
                           BindingResult result,
                           RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        try {
            int saved = attendanceService.saveBulkAttendance(user, form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Saved " + saved + " attendance record(s) for " + form.getDate() + " (Session " + form.getSessionNumber() + ").");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/attendance/mark?classId=" + form.getClassId()
                + "&subjectId=" + form.getSubjectId()
                + "&date=" + form.getDate()
                + "&sessionNumber=" + form.getSessionNumber();
    }

    @GetMapping("/records")
    public String records(@RequestParam(required = false) String classId,
                          @RequestParam(required = false) String subjectId,
                          @RequestParam(required = false) String studentId,
                          @RequestParam(required = false) AttendanceStatus status,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "15") int size,
                          Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Page<Attendance> recordsPage = attendanceService.filterRecords(
                user, classId, subjectId, studentId, status, startDate, endDate, PageRequest.of(page, size));

        Map<String, Student> studentMap = studentRepository.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, ClassRoom> classMap = classRoomRepository.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("recordsPage", recordsPage);
        model.addAttribute("studentMap", studentMap);
        model.addAttribute("classMap", classMap);
        model.addAttribute("subjectMap", subjectMap);
        model.addAttribute("classes", accessControlService.getAccessibleClasses(user));
        model.addAttribute("subjects", accessControlService.getAccessibleSubjects(user, classId));
        model.addAttribute("statuses", AttendanceStatus.values());
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("selectedStudentId", studentId);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("pageTitle", "Attendance Records");
        return "attendance/records";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Attendance record = attendanceService.getById(id);
        accessControlService.assertCanManageClassSubject(user, record.getClassId(), record.getSubjectId());

        AttendanceEditForm form = new AttendanceEditForm();
        form.setStatus(record.getStatus());
        form.setRemarks(record.getRemarks());

        model.addAttribute("record", record);
        model.addAttribute("student", studentRepository.findById(record.getStudentId()).orElse(null));
        model.addAttribute("classRoom", classRoomRepository.findById(record.getClassId()).orElse(null));
        model.addAttribute("subject", subjectRepository.findById(record.getSubjectId()).orElse(null));
        model.addAttribute("editForm", form);
        model.addAttribute("statuses", AttendanceStatus.values());
        model.addAttribute("pageTitle", "Edit Attendance Record");
        return "attendance/edit";
    }

    @PostMapping("/{id}/edit")
    public String saveEdit(@PathVariable String id,
                           @Valid @ModelAttribute("editForm") AttendanceEditForm form,
                           BindingResult result,
                           RedirectAttributes redirectAttributes,
                           Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Attendance record = attendanceService.getById(id);
        if (result.hasErrors()) {
            model.addAttribute("record", record);
            model.addAttribute("student", studentRepository.findById(record.getStudentId()).orElse(null));
            model.addAttribute("classRoom", classRoomRepository.findById(record.getClassId()).orElse(null));
            model.addAttribute("subject", subjectRepository.findById(record.getSubjectId()).orElse(null));
            model.addAttribute("statuses", AttendanceStatus.values());
            model.addAttribute("pageTitle", "Edit Attendance Record");
            return "attendance/edit";
        }
        attendanceService.editAttendance(id, user, form);
        redirectAttributes.addFlashAttribute("successMessage",
                "Attendance record updated and logged in audit history.");
        return "redirect:/attendance/" + id + "/history";
    }

    @GetMapping("/{id}/history")
    public String history(@PathVariable String id, Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Attendance record = attendanceService.getById(id);
        accessControlService.assertCanAccessStudent(user, record.getStudentId());

        model.addAttribute("record", record);
        model.addAttribute("student", studentRepository.findById(record.getStudentId()).orElse(null));
        model.addAttribute("classRoom", classRoomRepository.findById(record.getClassId()).orElse(null));
        model.addAttribute("subject", subjectRepository.findById(record.getSubjectId()).orElse(null));
        model.addAttribute("pageTitle", "Attendance Audit History");
        return "attendance/history";
    }

    @GetMapping("/my")
    public String myAttendance(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Student student = accessControlService.requireStudentProfile(user);
        model.addAttribute("student", student);
        model.addAttribute("classRoom", classRoomRepository.findById(student.getClassId()).orElse(null));
        model.addAttribute("overall", attendanceService.getStudentOverallSummary(student.getId()));
        model.addAttribute("subjectSummaries", attendanceService.getStudentSubjectSummaries(student.getId()));
        model.addAttribute("pageTitle", "My Attendance Summary");
        return "attendance/my";
    }

    @GetMapping("/calendar")
    public String calendar(@RequestParam(required = false) String month,
                           @RequestParam(required = false) String classId,
                           Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        YearMonth yearMonth;
        try {
            yearMonth = (month != null && !month.isBlank()) ? YearMonth.parse(month)
                    : YearMonth.from(DateTimeUtil.today(appProperties.getAttendance().getTimezone()));
        } catch (Exception e) {
            yearMonth = YearMonth.from(DateTimeUtil.today(appProperties.getAttendance().getTimezone()));
        }

        List<CalendarDayDto> days = attendanceService.buildMonthlyCalendar(user, yearMonth, classId);
        model.addAttribute("yearMonth", yearMonth);
        model.addAttribute("monthLabel", yearMonth.getMonth().name().charAt(0)
                + yearMonth.getMonth().name().substring(1).toLowerCase() + " " + yearMonth.getYear());
        model.addAttribute("prevMonth", yearMonth.minusMonths(1).toString());
        model.addAttribute("nextMonth", yearMonth.plusMonths(1).toString());
        model.addAttribute("calendarDays", days);
        model.addAttribute("classes", accessControlService.getAccessibleClasses(user));
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("pageTitle", "Attendance Calendar");
        return "attendance/calendar";
    }

    @GetMapping("/low")
    public String lowAttendance(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Set<String> scope = null;
        if (user.getRole() == Role.TEACHER) {
            Teacher t = accessControlService.requireTeacherProfile(user);
            scope = accessControlService.getAssignedClassIdsForTeacher(t);
        }
        model.addAttribute("alerts", lowAttendanceAlertService.findLowAttendanceAlerts(scope));
        model.addAttribute("pageTitle", "Low Attendance Alerts");
        return "attendance/low";
    }

    @PostMapping("/low/notify")
    public String notifyLowAttendance(RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Set<String> scope = null;
        if (user.getRole() == Role.TEACHER) {
            Teacher t = accessControlService.requireTeacherProfile(user);
            scope = accessControlService.getAssignedClassIdsForTeacher(t);
        }
        int count = lowAttendanceAlertService.scanAndSendAlerts(scope);
        redirectAttributes.addFlashAttribute("successMessage",
                count > 0 ? ("Sent " + count + " low attendance notification(s).")
                        : "No new alerts sent (either no students below threshold or alerts were recently sent).");
        return "redirect:/attendance/low";
    }
}
