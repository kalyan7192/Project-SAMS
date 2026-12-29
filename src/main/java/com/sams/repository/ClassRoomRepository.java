package com.sams.repository;

import com.sams.model.ClassRoom;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClassRoomRepository extends MongoRepository<ClassRoom, String> {
    Optional<ClassRoom> findByNameIgnoreCaseAndSectionIgnoreCaseAndAcademicYearIgnoreCase(
            String name, String section, String academicYear);
    List<ClassRoom> findByActiveTrueOrderByNameAscSectionAsc();
    List<ClassRoom> findByIdInAndActiveTrueOrderByNameAscSectionAsc(Collection<String> ids);
    List<ClassRoom> findByClassTeacherId(String teacherId);
    long countByActiveTrue();
    Page<ClassRoom> findByNameContainingIgnoreCaseOrSectionContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
            String name, String section, String department, Pageable pageable);
}
