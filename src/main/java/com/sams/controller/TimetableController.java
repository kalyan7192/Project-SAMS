package com.sams.controller;

import com.sams.dto.TimetableForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.*;
import com.sams.model.enums.Role;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.SubjectRepository;
import com.sams.repository.TeacherRepository;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.AccessControlService;
import com.sams.service.TimetableService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/timetables")
public class TimetableController {

    private final TimetableService timetableService;
    private final AccessControlService accessControlService;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;

    public TimetableController(TimetableService timetableService,
                               AccessControlService accessControlService,
                               ClassRoomRepository classRoomRepository,
                               SubjectRepository subjectRepository,
                               TeacherRepository teacherRepository) {
        this.timetableService = timetableService;
        this.accessControlService = accessControlService;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
    }

    @GetMapping
    public String view(@RequestParam(required = false) String classId, Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        List<Timetable> slots;
        if (user.getRole() == Role.ADMIN) {
            slots = (classId != null && !classId.isBlank())
                    ? timetableService.findForClass(classId)
                    : timetableService.findAllActive();
        } else if (user.getRole() == Role.TEACHER) {
            Teacher teacher = accessControlService.requireTeacherProfile(user);
            slots = timetableService.findForTeacher(teacher.getId());
        } else {
            Student student = accessControlService.requireStudentProfile(user);
            slots = timetableService.findForClass(student.getClassId());
        }

        Map<DayOfWeek, List<Timetable>> byDay = slots.stream()
                .collect(Collectors.groupingBy(Timetable::getDayOfWeek));

        model.addAttribute("days", List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY));
        model.addAttribute("slotsByDay", byDay);
        model.addAttribute("classes", accessControlService.getAccessibleClasses(user));
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("classMap", classRoomRepository.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a)));
        model.addAttribute("subjectMap", subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a)));
        model.addAttribute("teacherMap", teacherRepository.findAll().stream()
                .collect(Collectors.toMap(Teacher::getId, Function.identity(), (a, b) -> a)));
        model.addAttribute("pageTitle", "Class Timetable");
        return "timetables/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("timetableForm", new TimetableForm());
        populateRefs(model, false, "Add Timetable Slot");
        return "timetables/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("timetableForm") TimetableForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateRefs(model, false, "Add Timetable Slot");
            return "timetables/form";
        }
        try {
            timetableService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Timetable slot added successfully.");
            return "redirect:/timetables?classId=" + form.getClassId();
        } catch (BusinessRuleException | DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRefs(model, false, "Add Timetable Slot");
            return "timetables/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        Timetable t = timetableService.getById(id);
        TimetableForm form = new TimetableForm();
        form.setId(t.getId());
        form.setClassId(t.getClassId());
        form.setSubjectId(t.getSubjectId());
        form.setTeacherId(t.getTeacherId());
        form.setDayOfWeek(t.getDayOfWeek());
        form.setStartTime(t.getStartTime());
        form.setEndTime(t.getEndTime());
        form.setRoom(t.getRoom());
        form.setSessionNumber(t.getSessionNumber());
        form.setActive(t.isActive());

        model.addAttribute("timetableForm", form);
        populateRefs(model, true, "Edit Timetable Slot");
        return "timetables/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable String id,
                         @Valid @ModelAttribute("timetableForm") TimetableForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            populateRefs(model, true, "Edit Timetable Slot");
            return "timetables/form";
        }
        try {
            timetableService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Timetable slot updated successfully.");
            return "redirect:/timetables?classId=" + form.getClassId();
        } catch (BusinessRuleException | DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRefs(model, true, "Edit Timetable Slot");
            return "timetables/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String id, RedirectAttributes redirectAttributes) {
        timetableService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Timetable slot deleted.");
        return "redirect:/timetables";
    }

    private void populateRefs(Model model, boolean isEdit, String title) {
        model.addAttribute("classes", classRoomRepository.findByActiveTrueOrderByNameAscSectionAsc());
        model.addAttribute("subjects", subjectRepository.findByActiveTrueOrderByCodeAsc());
        model.addAttribute("teachers", teacherRepository.findByActiveTrueOrderByFirstNameAsc());
        model.addAttribute("days", List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY));
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("pageTitle", title);
    }
}
