package com.sams.service;

import com.sams.dto.TeacherForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.Teacher;
import com.sams.model.User;
import com.sams.model.enums.Role;
import com.sams.repository.TeacherRepository;
import com.sams.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public TeacherService(TeacherRepository teacherRepository,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          ActivityLogService activityLogService) {
        this.teacherRepository = teacherRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    public List<Teacher> findAllActive() {
        return teacherRepository.findByActiveTrueOrderByFirstNameAsc();
    }

    public List<Teacher> findAll() {
        return teacherRepository.findAll();
    }

    public Teacher getById(String id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher not found"));
    }

    public Teacher getByUserId(String userId) {
        return teacherRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher profile not found for user"));
    }

    public Page<Teacher> search(String query, Pageable pageable) {
        if (query != null && !query.isBlank()) {
            String q = query.trim();
            return teacherRepository
                    .findByEmployeeIdContainingIgnoreCaseOrFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
                            q, q, q, q, pageable);
        }
        return teacherRepository.findAll(pageable);
    }

    public Teacher create(TeacherForm form) {
        String empId = form.getEmployeeId().trim().toUpperCase();
        String email = form.getEmail().trim().toLowerCase();
        String username = (form.getUsername() == null || form.getUsername().isBlank())
                ? empId.toLowerCase().replaceAll("[^a-z0-9._-]", "")
                : form.getUsername().trim().toLowerCase();

        if (teacherRepository.existsByEmployeeIdIgnoreCase(empId)) {
            throw new DuplicateResourceException("Employee ID '" + empId + "' already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email '" + email + "' is already registered");
        }
        if (form.getPassword() == null || form.getPassword().trim().length() < 8) {
            throw new BusinessRuleException("A password of at least 8 characters is required when creating a teacher account.");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName((form.getFirstName().trim() + " " + form.getLastName().trim()).trim());
        user.setPhone(blankToNull(form.getPhone()));
        user.setRole(Role.TEACHER);
        user.setPasswordHash(passwordEncoder.encode(form.getPassword().trim()));
        user.setEnabled(form.isActive());
        User savedUser = userRepository.save(user);

        Teacher teacher = new Teacher();
        teacher.setUserId(savedUser.getId());
        teacher.setEmployeeId(empId);
        teacher.setFirstName(form.getFirstName().trim());
        teacher.setLastName(form.getLastName().trim());
        teacher.setEmail(email);
        teacher.setPhone(blankToNull(form.getPhone()));
        teacher.setDepartment(form.getDepartment().trim());
        teacher.setDesignation(blankToNull(form.getDesignation()));
        teacher.setAssignedClassIds(form.getAssignedClassIds());
        teacher.setAssignedSubjectIds(form.getAssignedSubjectIds());
        teacher.setActive(form.isActive());

        Teacher savedTeacher = teacherRepository.save(teacher);
        activityLogService.log("TEACHER_CREATED", "TEACHER", savedTeacher.getId(),
                "Created teacher " + savedTeacher.getFullName() + " (" + savedTeacher.getEmployeeId() + ")");
        return savedTeacher;
    }

    public Teacher update(String id, TeacherForm form) {
        Teacher teacher = getById(id);
        String empId = form.getEmployeeId().trim().toUpperCase();
        String email = form.getEmail().trim().toLowerCase();

        teacherRepository.findByEmployeeIdIgnoreCase(empId)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Employee ID '" + empId + "' is already assigned");
                });

        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(teacher.getUserId()))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Email '" + email + "' is already used by another account");
                });

        teacher.setEmployeeId(empId);
        teacher.setFirstName(form.getFirstName().trim());
        teacher.setLastName(form.getLastName().trim());
        teacher.setEmail(email);
        teacher.setPhone(blankToNull(form.getPhone()));
        teacher.setDepartment(form.getDepartment().trim());
        teacher.setDesignation(blankToNull(form.getDesignation()));
        teacher.setAssignedClassIds(form.getAssignedClassIds());
        teacher.setAssignedSubjectIds(form.getAssignedSubjectIds());
        teacher.setActive(form.isActive());

        Teacher saved = teacherRepository.save(teacher);

        userRepository.findById(teacher.getUserId()).ifPresent(user -> {
            user.setFullName(saved.getFullName());
            user.setEmail(email);
            user.setPhone(saved.getPhone());
            user.setEnabled(form.isActive());
            if (form.getPassword() != null && !form.getPassword().isBlank()) {
                if (form.getPassword().trim().length() < 8) {
                    throw new BusinessRuleException("Reset password must be at least 8 characters.");
                }
                user.setPasswordHash(passwordEncoder.encode(form.getPassword().trim()));
            }
            userRepository.save(user);
        });

        activityLogService.log("TEACHER_UPDATED", "TEACHER", saved.getId(),
                "Updated teacher " + saved.getFullName() + " (" + saved.getEmployeeId() + ")");
        return saved;
    }

    public void toggleActive(String id) {
        Teacher teacher = getById(id);
        boolean next = !teacher.isActive();
        teacher.setActive(next);
        teacherRepository.save(teacher);
        userRepository.findById(teacher.getUserId()).ifPresent(user -> {
            user.setEnabled(next);
            userRepository.save(user);
        });
        activityLogService.log(next ? "TEACHER_ACTIVATED" : "TEACHER_DEACTIVATED", "TEACHER", id,
                (next ? "Activated" : "Deactivated") + " teacher " + teacher.getEmployeeId());
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
