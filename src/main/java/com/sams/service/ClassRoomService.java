package com.sams.service;

import com.sams.dto.ClassRoomForm;
import com.sams.exception.DuplicateResourceException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.ClassRoom;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClassRoomService {

    private final ClassRoomRepository classRoomRepository;
    private final StudentRepository studentRepository;
    private final ActivityLogService activityLogService;

    public ClassRoomService(ClassRoomRepository classRoomRepository,
                            StudentRepository studentRepository,
                            ActivityLogService activityLogService) {
        this.classRoomRepository = classRoomRepository;
        this.studentRepository = studentRepository;
        this.activityLogService = activityLogService;
    }

    public List<ClassRoom> findAllActive() {
        return classRoomRepository.findByActiveTrueOrderByNameAscSectionAsc();
    }

    public List<ClassRoom> findAll() {
        return classRoomRepository.findAll();
    }

    public Page<ClassRoom> search(String query, Pageable pageable) {
        if (query != null && !query.isBlank()) {
            String q = query.trim();
            return classRoomRepository
                    .findByNameContainingIgnoreCaseOrSectionContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
                            q, q, q, pageable);
        }
        return classRoomRepository.findAll(pageable);
    }

    public ClassRoom getById(String id) {
        return classRoomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found"));
    }

    public long countStudents(String classId) {
        return studentRepository.countByClassIdAndActiveTrue(classId);
    }

    public ClassRoom create(ClassRoomForm form) {
        String name = form.getName().trim();
        String section = form.getSection().trim().toUpperCase();
        String year = form.getAcademicYear().trim();
        classRoomRepository.findByNameIgnoreCaseAndSectionIgnoreCaseAndAcademicYearIgnoreCase(name, section, year)
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Class " + name + " - " + section + " (" + year + ") already exists");
                });

        ClassRoom c = new ClassRoom();
        c.setName(name);
        c.setSection(section);
        c.setDepartment(form.getDepartment().trim());
        c.setSemester(form.getSemester());
        c.setAcademicYear(year);
        c.setClassTeacherId(blankToNull(form.getClassTeacherId()));
        c.setSubjectIds(form.getSubjectIds());
        c.setCapacity(form.getCapacity());
        c.setActive(form.isActive());

        ClassRoom saved = classRoomRepository.save(c);
        activityLogService.log("CLASS_CREATED", "CLASS", saved.getId(),
                "Created class " + saved.getDisplayName());
        return saved;
    }

    public ClassRoom update(String id, ClassRoomForm form) {
        ClassRoom c = getById(id);
        String name = form.getName().trim();
        String section = form.getSection().trim().toUpperCase();
        String year = form.getAcademicYear().trim();
        classRoomRepository.findByNameIgnoreCaseAndSectionIgnoreCaseAndAcademicYearIgnoreCase(name, section, year)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Another class " + name + " - " + section + " (" + year + ") already exists");
                });

        c.setName(name);
        c.setSection(section);
        c.setDepartment(form.getDepartment().trim());
        c.setSemester(form.getSemester());
        c.setAcademicYear(year);
        c.setClassTeacherId(blankToNull(form.getClassTeacherId()));
        c.setSubjectIds(form.getSubjectIds());
        c.setCapacity(form.getCapacity());
        c.setActive(form.isActive());

        ClassRoom saved = classRoomRepository.save(c);
        activityLogService.log("CLASS_UPDATED", "CLASS", saved.getId(),
                "Updated class " + saved.getDisplayName());
        return saved;
    }

    public void delete(String id) {
        ClassRoom c = getById(id);
        long studentCount = studentRepository.countByClassId(id);
        if (studentCount > 0) {
            c.setActive(false);
            classRoomRepository.save(c);
            activityLogService.log("CLASS_DEACTIVATED", "CLASS", id,
                    "Deactivated class " + c.getDisplayName() + " (has " + studentCount + " students)");
        } else {
            classRoomRepository.delete(c);
            activityLogService.log("CLASS_DELETED", "CLASS", id,
                    "Deleted class " + c.getDisplayName());
        }
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
