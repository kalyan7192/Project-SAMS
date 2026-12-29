package com.sams.controller;

import com.sams.dto.StudentForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.ClassRoom;
import com.sams.model.Student;
import com.sams.model.Teacher;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.AccessControlService;
import com.sams.service.AttendanceService;
import com.sams.service.ClassRoomService;
import com.sams.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class StudentController {

    private final StudentService studentService;
    private final ClassRoomService classRoomService;
    private final AttendanceService attendanceService;
    private final AccessControlService accessControlService;

    public StudentController(StudentService studentService,
                             ClassRoomService classRoomService,
                             AttendanceService attendanceService,
                             AccessControlService accessControlService) {
        this.studentService = studentService;
        this.classRoomService = classRoomService;
        this.attendanceService = attendanceService;
        this.accessControlService = accessControlService;
    }

    @GetMapping("/admin/students")
    public String listAdmin(@RequestParam(defaultValue = "") String q,
                            @RequestParam(defaultValue = "") String classId,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "15") int size,
                            Model model) {
        Page<Student> studentPage = studentService.search(q, classId,
                PageRequest.of(page, size, Sort.by("rollNumber").ascending()));
        Map<String, ClassRoom> classMap = classRoomService.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("studentsPage", studentPage);
        model.addAttribute("classes", classRoomService.findAllActive());
        model.addAttribute("classMap", classMap);
        model.addAttribute("q", q);
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("pageTitle", "Manage Students");
        return "admin/students/list";
    }

    @GetMapping("/admin/students/new")
    public String createForm(Model model) {
        model.addAttribute("studentForm", new StudentForm());
        model.addAttribute("classes", classRoomService.findAllActive());
        model.addAttribute("isEdit", false);
        model.addAttribute("pageTitle", "Add Student");
        return "admin/students/form";
    }

    @PostMapping("/admin/students/new")
    public String create(@Valid @ModelAttribute("studentForm") StudentForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            model.addAttribute("classes", classRoomService.findAllActive());
            model.addAttribute("isEdit", false);
            model.addAttribute("pageTitle", "Add Student");
            return "admin/students/form";
        }
        try {
            Student saved = studentService.create(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Student " + saved.getFullName() + " (" + saved.getRollNumber() + ") created successfully.");
            return "redirect:/admin/students";
        } catch (DuplicateResourceException | BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("classes", classRoomService.findAllActive());
            model.addAttribute("isEdit", false);
            model.addAttribute("pageTitle", "Add Student");
            return "admin/students/form";
        }
    }

    @GetMapping("/admin/students/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        Student s = studentService.getById(id);
        StudentForm form = new StudentForm();
        form.setId(s.getId());
        form.setRollNumber(s.getRollNumber());
        form.setFirstName(s.getFirstName());
        form.setLastName(s.getLastName());
        form.setEmail(s.getEmail());
        form.setPhone(s.getPhone());
        form.setClassId(s.getClassId());
        form.setDepartment(s.getDepartment());
        form.setSemester(s.getSemester());
        form.setGuardianName(s.getGuardianName());
        form.setGuardianPhone(s.getGuardianPhone());
        form.setAdmissionDate(s.getAdmissionDate());
        form.setActive(s.isActive());

        model.addAttribute("studentForm", form);
        model.addAttribute("classes", classRoomService.findAllActive());
        model.addAttribute("isEdit", true);
        model.addAttribute("pageTitle", "Edit Student");
        return "admin/students/form";
    }

    @PostMapping("/admin/students/{id}/edit")
    public String update(@PathVariable String id,
                         @Valid @ModelAttribute("studentForm") StudentForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            model.addAttribute("classes", classRoomService.findAllActive());
            model.addAttribute("isEdit", true);
            model.addAttribute("pageTitle", "Edit Student");
            return "admin/students/form";
        }
        try {
            studentService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Student record updated successfully.");
            return "redirect:/admin/students";
        } catch (DuplicateResourceException | BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("classes", classRoomService.findAllActive());
            model.addAttribute("isEdit", true);
            model.addAttribute("pageTitle", "Edit Student");
            return "admin/students/form";
        }
    }

    @PostMapping("/admin/students/{id}/toggle-active")
    public String toggleActive(@PathVariable String id, RedirectAttributes redirectAttributes) {
        studentService.toggleActive(id);
        redirectAttributes.addFlashAttribute("successMessage", "Student account status updated.");
        return "redirect:/admin/students";
    }

    @GetMapping("/students/{id}")
    public String viewStudentDetail(@PathVariable String id, Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        accessControlService.assertCanAccessStudent(user, id);
        Student student = studentService.getById(id);
        ClassRoom classRoom = classRoomService.getById(student.getClassId());

        model.addAttribute("student", student);
        model.addAttribute("classRoom", classRoom);
        model.addAttribute("overall", attendanceService.getStudentOverallSummary(id));
        model.addAttribute("subjectSummaries", attendanceService.getStudentSubjectSummaries(id));
        model.addAttribute("pageTitle", student.getFullName() + " - Attendance Profile");
        return "students/detail";
    }

    @GetMapping("/teacher/students")
    public String listTeacherStudents(@RequestParam(defaultValue = "") String classId, Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        Teacher teacher = accessControlService.requireTeacherProfile(user);
        Set<String> classIds = accessControlService.getAssignedClassIdsForTeacher(teacher);
        List<ClassRoom> classes = accessControlService.getAccessibleClasses(user);
        List<Student> students;
        if (classId != null && !classId.isBlank() && classIds.contains(classId)) {
            students = studentService.findByClassActive(classId);
        } else {
            students = studentService.findByClassesActive(classIds);
        }
        Map<String, ClassRoom> classMap = classes.stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));

        model.addAttribute("students", students);
        model.addAttribute("classes", classes);
        model.addAttribute("classMap", classMap);
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("pageTitle", "My Class Students");
        return "teacher/students";
    }
}
