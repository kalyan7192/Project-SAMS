package com.sams.controller;

import com.sams.dto.ClassRoomForm;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.ClassRoom;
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

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/classes")
public class ClassRoomController {

    private final ClassRoomService classRoomService;
    private final TeacherService teacherService;
    private final SubjectService subjectService;

    public ClassRoomController(ClassRoomService classRoomService,
                               TeacherService teacherService,
                               SubjectService subjectService) {
        this.classRoomService = classRoomService;
        this.teacherService = teacherService;
        this.subjectService = subjectService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "15") int size,
                       Model model) {
        Page<ClassRoom> classesPage = classRoomService.search(q,
                PageRequest.of(page, size, Sort.by("name").ascending().and(Sort.by("section").ascending())));
        Map<String, Teacher> teacherMap = teacherService.findAll().stream()
                .collect(Collectors.toMap(Teacher::getId, Function.identity(), (a, b) -> a));
        Map<String, Long> studentCounts = new HashMap<>();
        for (ClassRoom c : classesPage.getContent()) {
            studentCounts.put(c.getId(), classRoomService.countStudents(c.getId()));
        }

        model.addAttribute("classesPage", classesPage);
        model.addAttribute("teacherMap", teacherMap);
        model.addAttribute("studentCounts", studentCounts);
        model.addAttribute("q", q);
        model.addAttribute("pageTitle", "Manage Classes");
        return "admin/classes/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("classForm", new ClassRoomForm());
        populateRefs(model, false, "Add Class");
        return "admin/classes/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("classForm") ClassRoomForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateRefs(model, false, "Add Class");
            return "admin/classes/form";
        }
        try {
            ClassRoom saved = classRoomService.create(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Class " + saved.getDisplayName() + " created successfully.");
            return "redirect:/admin/classes";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRefs(model, false, "Add Class");
            return "admin/classes/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        ClassRoom c = classRoomService.getById(id);
        ClassRoomForm form = new ClassRoomForm();
        form.setId(c.getId());
        form.setName(c.getName());
        form.setSection(c.getSection());
        form.setDepartment(c.getDepartment());
        form.setSemester(c.getSemester());
        form.setAcademicYear(c.getAcademicYear());
        form.setClassTeacherId(c.getClassTeacherId());
        form.setSubjectIds(c.getSubjectIds());
        form.setCapacity(c.getCapacity());
        form.setActive(c.isActive());

        model.addAttribute("classForm", form);
        populateRefs(model, true, "Edit Class");
        return "admin/classes/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable String id,
                         @Valid @ModelAttribute("classForm") ClassRoomForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateRefs(model, true, "Edit Class");
            return "admin/classes/form";
        }
        try {
            classRoomService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Class updated successfully.");
            return "redirect:/admin/classes";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRefs(model, true, "Edit Class");
            return "admin/classes/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String id, RedirectAttributes redirectAttributes) {
        classRoomService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Class removed or deactivated successfully.");
        return "redirect:/admin/classes";
    }

    private void populateRefs(Model model, boolean isEdit, String title) {
        model.addAttribute("teachers", teacherService.findAllActive());
        model.addAttribute("subjects", subjectService.findAllActive());
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("pageTitle", title);
    }
}
