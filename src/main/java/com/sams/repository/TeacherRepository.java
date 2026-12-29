package com.sams.repository;

import com.sams.model.Teacher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TeacherRepository extends MongoRepository<Teacher, String> {
    Optional<Teacher> findByUserId(String userId);
    Optional<Teacher> findByEmployeeIdIgnoreCase(String employeeId);
    boolean existsByEmployeeIdIgnoreCase(String employeeId);
    boolean existsByEmailIgnoreCase(String email);
    List<Teacher> findByActiveTrueOrderByFirstNameAsc();
    List<Teacher> findByAssignedClassIdsContaining(String classId);
    List<Teacher> findByAssignedSubjectIdsContaining(String subjectId);
    long countByActiveTrue();
    Page<Teacher> findByEmployeeIdContainingIgnoreCaseOrFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
            String employeeId, String firstName, String lastName, String department, Pageable pageable);
}
