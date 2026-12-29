package com.sams.controller;

import com.sams.dto.SubjectForm;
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
@RequestMapping("/admin/subjects")
public class SubjectController {

    private final SubjectService subjectService;
    private final TeacherService teacherService;
    private final ClassRoomService classRoomService;

    public SubjectController(SubjectService subjectService,
                             TeacherService teacherService,
                             ClassRoomService classRoomService) {
        this.subjectService = subjectService;
        this.teacherService = teacherService;
        this.classRoomService = classRoomService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       Model model) {
        Page<Subject> subjectsPage = subjectService.search(q,
                PageRequest.of(page, size, Sort.by("code").ascending()));
        Map<String, Teacher> teacherMap = teacherService.findAll().stream()
                .collect(Collectors.toMap(Teacher::getId, Function.identity(), (a, b) -> a));
        Map<String, ClassRoom> classMap = classRoomService.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("subjectsPage", subjectsPage);
        model.addAttribute("teacherMap", teacherMap);
        model.addAttribute("classMap", classMap);
        model.addAttribute("q", q);
        model.addAttribute("pageTitle", "Manage Subjects");
        return "admin/subjects/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("subjectForm", new SubjectForm());
        populateRefs(model, false, "Add Subject");
        return "admin/subjects/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("subjectForm") SubjectForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateRefs(model, false, "Add Subject");
            return "admin/subjects/form";
        }
        try {
            Subject saved = subjectService.create(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Subject " + saved.getDisplayName() + " created successfully.");
            return "redirect:/admin/subjects";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRefs(model, false, "Add Subject");
            return "admin/subjects/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        Subject s = subjectService.getById(id);
        SubjectForm form = new SubjectForm();
        form.setId(s.getId());
        form.setCode(s.getCode());
        form.setName(s.getName());
        form.setDepartment(s.getDepartment());
        form.setSemester(s.getSemester());
        form.setCredits(s.getCredits());
        form.setDescription(s.getDescription());
        form.setTeacherId(s.getTeacherId());
        form.setClassIds(s.getClassIds());
        form.setActive(s.isActive());

        model.addAttribute("subjectForm", form);
        populateRefs(model, true, "Edit Subject");
        return "admin/subjects/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable String id,
                         @Valid @ModelAttribute("subjectForm") SubjectForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateRefs(model, true, "Edit Subject");
            return "admin/subjects/form";
        }
        try {
            subjectService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Subject updated successfully.");
            return "redirect:/admin/subjects";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRefs(model, true, "Edit Subject");
            return "admin/subjects/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String id, RedirectAttributes redirectAttributes) {
        subjectService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Subject deactivated successfully.");
        return "redirect:/admin/subjects";
    }

    private void populateRefs(Model model, boolean isEdit, String title) {
        model.addAttribute("teachers", teacherService.findAllActive());
        model.addAttribute("classes", classRoomService.findAllActive());
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("pageTitle", title);
    }
}
