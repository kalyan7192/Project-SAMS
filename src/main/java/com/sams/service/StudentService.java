package com.sams.service;

import com.sams.dto.StudentForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.ClassRoom;
import com.sams.model.Student;
import com.sams.model.User;
import com.sams.model.enums.Role;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.StudentRepository;
import com.sams.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ClassRoomRepository classRoomRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public StudentService(StudentRepository studentRepository,
                          UserRepository userRepository,
                          ClassRoomRepository classRoomRepository,
                          PasswordEncoder passwordEncoder,
                          ActivityLogService activityLogService) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.classRoomRepository = classRoomRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    public Student getById(String id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    public Student getByUserId(String userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for user"));
    }

    public List<Student> findByClassActive(String classId) {
        return studentRepository.findByClassIdAndActiveTrueOrderByRollNumberAsc(classId);
    }

    public List<Student> findByClassesActive(Collection<String> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        return studentRepository.findByClassIdInAndActiveTrueOrderByRollNumberAsc(classIds);
    }

    public Page<Student> search(String query, String classId, Pageable pageable) {
        if (query != null && !query.isBlank()) {
            String q = query.trim();
            return studentRepository
                    .findByRollNumberContainingIgnoreCaseOrFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                            q, q, q, q, pageable);
        }
        if (classId != null && !classId.isBlank()) {
            return studentRepository.findByClassId(classId.trim(), pageable);
        }
        return studentRepository.findAll(pageable);
    }

    public Student create(StudentForm form) {
        String roll = form.getRollNumber().trim().toUpperCase();
        String email = form.getEmail().trim().toLowerCase();
        String username = (form.getUsername() == null || form.getUsername().isBlank())
                ? roll.toLowerCase().replaceAll("[^a-z0-9._-]", "")
                : form.getUsername().trim().toLowerCase();

        if (studentRepository.existsByRollNumberIgnoreCase(roll)) {
            throw new DuplicateResourceException("Roll number '" + roll + "' already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email '" + email + "' is already registered");
        }
        if (form.getPassword() == null || form.getPassword().trim().length() < 8) {
            throw new BusinessRuleException("A password of at least 8 characters is required when creating a student account.");
        }

        ClassRoom classRoom = classRoomRepository.findById(form.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected class not found"));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName((form.getFirstName().trim() + " " + form.getLastName().trim()).trim());
        user.setPhone(blankToNull(form.getPhone()));
        user.setRole(Role.STUDENT);
        user.setPasswordHash(passwordEncoder.encode(form.getPassword().trim()));
        user.setEnabled(form.isActive());
        User savedUser = userRepository.save(user);

        Student student = new Student();
        student.setUserId(savedUser.getId());
        student.setRollNumber(roll);
        student.setFirstName(form.getFirstName().trim());
        student.setLastName(form.getLastName().trim());
        student.setEmail(email);
        student.setPhone(blankToNull(form.getPhone()));
        student.setClassId(classRoom.getId());
        student.setDepartment(form.getDepartment() != null && !form.getDepartment().isBlank()
                ? form.getDepartment().trim() : classRoom.getDepartment());
        student.setSemester(form.getSemester());
        student.setGuardianName(blankToNull(form.getGuardianName()));
        student.setGuardianPhone(blankToNull(form.getGuardianPhone()));
        student.setAdmissionDate(form.getAdmissionDate() != null ? form.getAdmissionDate() : LocalDate.now());
        student.setActive(form.isActive());

        Student savedStudent = studentRepository.save(student);
        activityLogService.log("STUDENT_CREATED", "STUDENT", savedStudent.getId(),
                "Created student " + savedStudent.getFullName() + " (" + savedStudent.getRollNumber() + ")");
        return savedStudent;
    }

    public Student update(String id, StudentForm form) {
        Student student = getById(id);
        String roll = form.getRollNumber().trim().toUpperCase();
        String email = form.getEmail().trim().toLowerCase();

        studentRepository.findByRollNumberIgnoreCase(roll)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Roll number '" + roll + "' is already assigned to another student");
                });

        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(student.getUserId()))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Email '" + email + "' is already used by another account");
                });

        ClassRoom classRoom = classRoomRepository.findById(form.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected class not found"));

        student.setRollNumber(roll);
        student.setFirstName(form.getFirstName().trim());
        student.setLastName(form.getLastName().trim());
        student.setEmail(email);
        student.setPhone(blankToNull(form.getPhone()));
        student.setClassId(classRoom.getId());
        student.setDepartment(form.getDepartment() != null && !form.getDepartment().isBlank()
                ? form.getDepartment().trim() : classRoom.getDepartment());
        student.setSemester(form.getSemester());
        student.setGuardianName(blankToNull(form.getGuardianName()));
        student.setGuardianPhone(blankToNull(form.getGuardianPhone()));
        if (form.getAdmissionDate() != null) {
            student.setAdmissionDate(form.getAdmissionDate());
        }
        student.setActive(form.isActive());
        Student saved = studentRepository.save(student);

        userRepository.findById(student.getUserId()).ifPresent(user -> {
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

        activityLogService.log("STUDENT_UPDATED", "STUDENT", saved.getId(),
                "Updated student " + saved.getFullName() + " (" + saved.getRollNumber() + ")");
        return saved;
    }

    public void toggleActive(String id) {
        Student student = getById(id);
        boolean next = !student.isActive();
        student.setActive(next);
        studentRepository.save(student);
        userRepository.findById(student.getUserId()).ifPresent(user -> {
            user.setEnabled(next);
            userRepository.save(user);
        });
        activityLogService.log(next ? "STUDENT_ACTIVATED" : "STUDENT_DEACTIVATED", "STUDENT", id,
                (next ? "Activated" : "Deactivated") + " student " + student.getRollNumber());
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
