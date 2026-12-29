package com.sams.controller;

import com.sams.dto.TeacherForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.ClassRoom;
import com.sams.model.Subject;
import com.sams.model.Teacher;
import com.sams.service.ClassRoomService;
import com.sams.service.SubjectService;
import com.sams.service.TeacherService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/teachers")
public class TeacherController {

    private final TeacherService teacherService;
    private final ClassRoomService classRoomService;
    private final SubjectService subjectService;

    public TeacherController(TeacherService teacherService,
                             ClassRoomService classRoomService,
                             SubjectService subjectService) {
        this.teacherService = teacherService;
        this.classRoomService = classRoomService;
        this.subjectService = subjectService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       Model model) {
        Page<Teacher> teachersPage = teacherService.search(q,
                PageRequest.of(page, size, Sort.by("employeeId").ascending()));
        Map<String, ClassRoom> classMap = classRoomService.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));
        Map<String, Subject> subjectMap = subjectService.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("teachersPage", teachersPage);
        model.addAttribute("classMap", classMap);
        model.addAttribute("subjectMap", subjectMap);
        model.addAttribute("q", q);
        model.addAttribute("pageTitle", "Manage Teachers");
        return "admin/teachers/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("teacherForm", new TeacherForm());
        model.addAttribute("classes", classRoomService.findAllActive());
        model.addAttribute("subjects", subjectService.findAllActive());
        model.addAttribute("isEdit", false);
        model.addAttribute("pageTitle", "Add Teacher");
        return "admin/teachers/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("teacherForm") TeacherForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateFormRefs(model, false, "Add Teacher");
            return "admin/teachers/form";
        }
        try {
            Teacher saved = teacherService.create(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Teacher " + saved.getFullName() + " (" + saved.getEmployeeId() + ") added successfully.");
            return "redirect:/admin/teachers";
        } catch (DuplicateResourceException | BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateFormRefs(model, false, "Add Teacher");
            return "admin/teachers/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        Teacher t = teacherService.getById(id);
        TeacherForm form = new TeacherForm();
        form.setId(t.getId());
        form.setEmployeeId(t.getEmployeeId());
        form.setFirstName(t.getFirstName());
        form.setLastName(t.getLastName());
        form.setEmail(t.getEmail());
        form.setPhone(t.getPhone());
        form.setDepartment(t.getDepartment());
        form.setDesignation(t.getDesignation());
        form.setAssignedClassIds(t.getAssignedClassIds());
        form.setAssignedSubjectIds(t.getAssignedSubjectIds());
        form.setActive(t.isActive());

        model.addAttribute("teacherForm", form);
        populateFormRefs(model, true, "Edit Teacher");
        return "admin/teachers/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable String id,
                         @Valid @ModelAttribute("teacherForm") TeacherForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateFormRefs(model, true, "Edit Teacher");
            return "admin/teachers/form";
        }
        try {
            teacherService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Teacher updated successfully.");
            return "redirect:/admin/teachers";
        } catch (DuplicateResourceException | BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateFormRefs(model, true, "Edit Teacher");
            return "admin/teachers/form";
        }
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(@PathVariable String id, RedirectAttributes redirectAttributes) {
        teacherService.toggleActive(id);
        redirectAttributes.addFlashAttribute("successMessage", "Teacher account status updated.");
        return "redirect:/admin/teachers";
    }

    private void populateFormRefs(Model model, boolean isEdit, String title) {
        model.addAttribute("classes", classRoomService.findAllActive());
        model.addAttribute("subjects", subjectService.findAllActive());
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("pageTitle", title);
    }
}
