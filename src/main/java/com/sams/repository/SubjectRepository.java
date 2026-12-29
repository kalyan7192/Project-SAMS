package com.sams.repository;

import com.sams.model.Subject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends MongoRepository<Subject, String> {
    Optional<Subject> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Subject> findByActiveTrueOrderByCodeAsc();
    List<Subject> findByIdInAndActiveTrueOrderByCodeAsc(Collection<String> ids);
    List<Subject> findByClassIdsContainingAndActiveTrueOrderByCodeAsc(String classId);
    List<Subject> findByTeacherIdAndActiveTrueOrderByCodeAsc(String teacherId);
    long countByActiveTrue();
    Page<Subject> findByCodeContainingIgnoreCaseOrNameContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
            String code, String name, String department, Pageable pageable);
}
