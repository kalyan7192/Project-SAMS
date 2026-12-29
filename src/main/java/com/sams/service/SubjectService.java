package com.sams.service;

import com.sams.dto.SubjectForm;
import com.sams.exception.DuplicateResourceException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.ClassRoom;
import com.sams.model.Subject;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.SubjectRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final ClassRoomRepository classRoomRepository;
    private final ActivityLogService activityLogService;

    public SubjectService(SubjectRepository subjectRepository,
                          ClassRoomRepository classRoomRepository,
                          ActivityLogService activityLogService) {
        this.subjectRepository = subjectRepository;
        this.classRoomRepository = classRoomRepository;
        this.activityLogService = activityLogService;
    }

    public List<Subject> findAllActive() {
        return subjectRepository.findByActiveTrueOrderByCodeAsc();
    }

    public List<Subject> findAll() {
        return subjectRepository.findAll();
    }

    public Page<Subject> search(String query, Pageable pageable) {
        if (query != null && !query.isBlank()) {
            String q = query.trim();
            return subjectRepository
                    .findByCodeContainingIgnoreCaseOrNameContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
                            q, q, q, pageable);
        }
        return subjectRepository.findAll(pageable);
    }

    public Subject getById(String id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));
    }

    public Subject create(SubjectForm form) {
        String code = form.getCode().trim().toUpperCase();
        if (subjectRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Subject code '" + code + "' already exists");
        }
        Subject s = new Subject();
        s.setCode(code);
        s.setName(form.getName().trim());
        s.setDepartment(form.getDepartment().trim());
        s.setSemester(form.getSemester());
        s.setCredits(form.getCredits());
        s.setDescription(blankToNull(form.getDescription()));
        s.setTeacherId(blankToNull(form.getTeacherId()));
        s.setClassIds(form.getClassIds());
        s.setActive(form.isActive());

        Subject saved = subjectRepository.save(s);
        syncSubjectWithClasses(saved);
        activityLogService.log("SUBJECT_CREATED", "SUBJECT", saved.getId(),
                "Created subject " + saved.getDisplayName());
        return saved;
    }

    public Subject update(String id, SubjectForm form) {
        Subject s = getById(id);
        String code = form.getCode().trim().toUpperCase();
        subjectRepository.findByCodeIgnoreCase(code)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Another subject with code '" + code + "' already exists");
                });

        s.setCode(code);
        s.setName(form.getName().trim());
        s.setDepartment(form.getDepartment().trim());
        s.setSemester(form.getSemester());
        s.setCredits(form.getCredits());
        s.setDescription(blankToNull(form.getDescription()));
        s.setTeacherId(blankToNull(form.getTeacherId()));
        s.setClassIds(form.getClassIds());
        s.setActive(form.isActive());

        Subject saved = subjectRepository.save(s);
        syncSubjectWithClasses(saved);
        activityLogService.log("SUBJECT_UPDATED", "SUBJECT", saved.getId(),
                "Updated subject " + saved.getDisplayName());
        return saved;
    }

    public void delete(String id) {
        Subject s = getById(id);
        s.setActive(false);
        subjectRepository.save(s);
        activityLogService.log("SUBJECT_DEACTIVATED", "SUBJECT", id,
                "Deactivated subject " + s.getDisplayName());
    }

    private void syncSubjectWithClasses(Subject subject) {
        if (subject.getClassIds() == null) {
            return;
        }
        for (String classId : subject.getClassIds()) {
            ClassRoom c = classRoomRepository.findById(classId).orElse(null);
            if (c != null && !c.getSubjectIds().contains(subject.getId())) {
                c.getSubjectIds().add(subject.getId());
                classRoomRepository.save(c);
            }
        }
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
