package com.sams.controller;

import com.sams.dto.LeaveRequestForm;
import com.sams.dto.LeaveReviewForm;
import com.sams.exception.BusinessRuleException;
import com.sams.model.ClassRoom;
import com.sams.model.LeaveRequest;
import com.sams.model.Student;
import com.sams.model.Subject;
import com.sams.model.enums.LeaveStatus;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.StudentRepository;
import com.sams.repository.SubjectRepository;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.AccessControlService;
import com.sams.service.LeaveRequestService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/leaves")
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;
    private final AccessControlService accessControlService;
    private final StudentRepository studentRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;

    public LeaveRequestController(LeaveRequestService leaveRequestService,
                                  AccessControlService accessControlService,
                                  StudentRepository studentRepository,
                                  ClassRoomRepository classRoomRepository,
                                  SubjectRepository subjectRepository) {
        this.leaveRequestService = leaveRequestService;
        this.accessControlService = accessControlService;
        this.studentRepository = studentRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
    }

    @GetMapping
    public String list(@RequestParam(required = false) LeaveStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Page<LeaveRequest> leavesPage = leaveRequestService.getForUser(user, status, PageRequest.of(page, size));

        Map<String, Student> studentMap = studentRepository.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, ClassRoom> classMap = classRoomRepository.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("leavesPage", leavesPage);
        model.addAttribute("studentMap", studentMap);
        model.addAttribute("classMap", classMap);
        model.addAttribute("subjectMap", subjectMap);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", LeaveStatus.values());
        model.addAttribute("pageTitle", "Leave Requests");
        return "leaves/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Student student = accessControlService.requireStudentProfile(user);
        model.addAttribute("leaveForm", new LeaveRequestForm());
        model.addAttribute("subjects", subjectRepository.findByClassIdsContainingAndActiveTrueOrderByCodeAsc(student.getClassId()));
        model.addAttribute("pageTitle", "Apply for Leave");
        return "leaves/form";
    }

    @PostMapping("/new")
    public String submit(@Valid @ModelAttribute("leaveForm") LeaveRequestForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        if (result.hasErrors()) {
            Student student = accessControlService.requireStudentProfile(user);
            model.addAttribute("subjects", subjectRepository.findByClassIdsContainingAndActiveTrueOrderByCodeAsc(student.getClassId()));
            model.addAttribute("pageTitle", "Apply for Leave");
            return "leaves/form";
        }
        try {
            leaveRequestService.submit(user, form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Leave request submitted and sent for approval.");
            return "redirect:/leaves";
        } catch (BusinessRuleException ex) {
            Student student = accessControlService.requireStudentProfile(user);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("subjects", subjectRepository.findByClassIdsContainingAndActiveTrueOrderByCodeAsc(student.getClassId()));
            model.addAttribute("pageTitle", "Apply for Leave");
            return "leaves/form";
        }
    }

    @PostMapping("/{id}/review")
    public String review(@PathVariable String id,
                         @Valid @ModelAttribute LeaveReviewForm form,
                         RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        try {
            leaveRequestService.review(id, user, form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Leave request marked as " + form.getDecision().getDisplayName() + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/leaves";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable String id, RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        try {
            leaveRequestService.cancel(id, user);
            redirectAttributes.addFlashAttribute("successMessage", "Leave request cancelled.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/leaves";
    }
}
