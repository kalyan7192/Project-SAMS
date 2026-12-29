package com.sams.repository;

import com.sams.model.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends MongoRepository<Student, String> {
    Optional<Student> findByUserId(String userId);
    Optional<Student> findByRollNumberIgnoreCase(String rollNumber);
    boolean existsByRollNumberIgnoreCase(String rollNumber);
    boolean existsByEmailIgnoreCase(String email);
    List<Student> findByClassIdAndActiveTrueOrderByRollNumberAsc(String classId);
    List<Student> findByClassIdOrderByRollNumberAsc(String classId);
    List<Student> findByClassIdInAndActiveTrueOrderByRollNumberAsc(Collection<String> classIds);
    long countByClassId(String classId);
    long countByClassIdAndActiveTrue(String classId);
    long countByActiveTrue();
    Page<Student> findByClassId(String classId, Pageable pageable);
    Page<Student> findByRollNumberContainingIgnoreCaseOrFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String rollNumber, String firstName, String lastName, String email, Pageable pageable);
}
