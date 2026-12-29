package com.sams.controller;

import com.sams.config.AppProperties;
import com.sams.dto.QrSessionCreateForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.Attendance;
import com.sams.model.ClassRoom;
import com.sams.model.QrSession;
import com.sams.model.Student;
import com.sams.model.Subject;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.StudentRepository;
import com.sams.repository.SubjectRepository;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.AccessControlService;
import com.sams.service.QrSessionService;
import com.sams.util.DateTimeUtil;
import com.sams.util.QrCodeGenerator;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/qr")
public class QrAttendanceController {

    private final QrSessionService qrSessionService;
    private final AccessControlService accessControlService;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final StudentRepository studentRepository;
    private final AppProperties appProperties;

    public QrAttendanceController(QrSessionService qrSessionService,
                                  AccessControlService accessControlService,
                                  ClassRoomRepository classRoomRepository,
                                  SubjectRepository subjectRepository,
                                  StudentRepository studentRepository,
                                  AppProperties appProperties) {
        this.qrSessionService = qrSessionService;
        this.accessControlService = accessControlService;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.studentRepository = studentRepository;
        this.appProperties = appProperties;
    }

    @GetMapping("/sessions")
    public String sessionsPage(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        QrSessionCreateForm form = new QrSessionCreateForm();
        form.setDate(DateTimeUtil.today(appProperties.getAttendance().getTimezone()));
        form.setDurationMinutes(appProperties.getQr().getDefaultDurationMinutes());

        Map<String, ClassRoom> classMap = classRoomRepository.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("createForm", form);
        model.addAttribute("classes", accessControlService.getAccessibleClasses(user));
        model.addAttribute("subjects", accessControlService.getAccessibleSubjects(user, null));
        model.addAttribute("sessions", qrSessionService.listForUser(user));
        model.addAttribute("classMap", classMap);
        model.addAttribute("subjectMap", subjectMap);
        model.addAttribute("nowInstant", Instant.now());
        model.addAttribute("pageTitle", "QR Attendance Sessions");
        return "qr/sessions";
    }

    @PostMapping("/sessions")
    public String createSession(@Valid @ModelAttribute("createForm") QrSessionCreateForm form,
                                BindingResult result,
                                HttpSession httpSession,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in valid QR session parameters.");
            return "redirect:/qr/sessions";
        }
        try {
            QrSessionService.CreatedQrSession created = qrSessionService.createSession(user, form);
            // Keep raw token briefly in creator's server session ONLY so ZXing can render the QR PNG without storing raw token in MongoDB
            httpSession.setAttribute("qr_raw_" + created.session().getId(), created.rawToken());
            return "redirect:/qr/sessions/" + created.session().getId();
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/qr/sessions";
        }
    }

    @GetMapping("/sessions/{id}")
    public String viewSession(@PathVariable String id, HttpSession httpSession, Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        QrSession qrSession = qrSessionService.getByIdAuthorized(user, id);
        String rawToken = (String) httpSession.getAttribute("qr_raw_" + id);

        List<Student> scannedStudents = qrSession.getScannedStudentIds().isEmpty()
                ? List.of()
                : studentRepository.findAllById(qrSession.getScannedStudentIds());

        model.addAttribute("qrSession", qrSession);
        model.addAttribute("classRoom", classRoomRepository.findById(qrSession.getClassId()).orElse(null));
        model.addAttribute("subject", subjectRepository.findById(qrSession.getSubjectId()).orElse(null));
        model.addAttribute("hasRawToken", rawToken != null);
        model.addAttribute("checkInUrl", rawToken != null ? qrSessionService.buildCheckInUrl(rawToken) : null);
        model.addAttribute("scannedStudents", scannedStudents);
        model.addAttribute("isOpen", qrSession.isCurrentlyOpen(Instant.now()));
        model.addAttribute("expiresAtEpochMs", qrSession.getExpiresAt().toEpochMilli());
        model.addAttribute("pageTitle", "Live QR Session - " + qrSession.getShortCode());
        return "qr/session-detail";
    }

    @GetMapping("/sessions/{id}/image")
    public ResponseEntity<byte[]> qrImage(@PathVariable String id, HttpSession httpSession) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        QrSession qrSession = qrSessionService.getByIdAuthorized(user, id);
        String rawToken = (String) httpSession.getAttribute("qr_raw_" + id);
        String payload = (rawToken != null)
                ? qrSessionService.buildCheckInUrl(rawToken)
                : qrSession.getShortCode();
        byte[] png = QrCodeGenerator.generatePng(payload, 320, 320);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(png);
    }

    @PostMapping("/sessions/{id}/close")
    public String closeSession(@PathVariable String id, HttpSession httpSession, RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        qrSessionService.closeSession(user, id);
        httpSession.removeAttribute("qr_raw_" + id);
        redirectAttributes.addFlashAttribute("successMessage", "QR session closed successfully.");
        return "redirect:/qr/sessions/" + id;
    }

    @GetMapping("/scan")
    public String scanPage(Model model) {
        model.addAttribute("pageTitle", "QR Attendance Check-In");
        return "qr/scan";
    }

    @GetMapping("/check-in")
    public String checkInFromLink(@RequestParam(required = false) String token,
                                  RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        if (token == null || token.isBlank()) {
            return "redirect:/qr/scan";
        }
        try {
            Attendance saved = qrSessionService.checkInStudent(user, token);
            Subject subject = subjectRepository.findById(saved.getSubjectId()).orElse(null);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Check-in successful! Marked " + saved.getStatus().getDisplayName()
                            + (subject != null ? " for " + subject.getDisplayName() : "")
                            + " on " + saved.getDate() + ".");
            return "redirect:/attendance/my";
        } catch (BusinessRuleException | DuplicateResourceException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/qr/scan";
        }
    }

    @PostMapping("/check-in")
    public String checkInSubmit(@RequestParam String codeOrToken,
                                RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        try {
            Attendance saved = qrSessionService.checkInStudent(user, codeOrToken);
            Subject subject = subjectRepository.findById(saved.getSubjectId()).orElse(null);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Check-in successful! Marked " + saved.getStatus().getDisplayName()
                            + (subject != null ? " for " + subject.getDisplayName() : "")
                            + " on " + saved.getDate() + ".");
            return "redirect:/attendance/my";
        } catch (BusinessRuleException | DuplicateResourceException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/qr/scan";
        }
    }
}
