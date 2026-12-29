package com.sams.repository;

import com.sams.model.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends MongoRepository<Attendance, String> {
    Optional<Attendance> findByStudentIdAndClassIdAndSubjectIdAndDateAndSessionNumber(
            String studentId, String classId, String subjectId, LocalDate date, int sessionNumber);

    List<Attendance> findByClassIdAndSubjectIdAndDateAndSessionNumber(
            String classId, String subjectId, LocalDate date, int sessionNumber);

    List<Attendance> findByClassIdAndSubjectIdAndDateBetweenOrderByDateAscSessionNumberAsc(
            String classId, String subjectId, LocalDate startDate, LocalDate endDate);

    List<Attendance> findByClassIdAndDateBetweenOrderByDateAsc(String classId, LocalDate startDate, LocalDate endDate);

    List<Attendance> findByClassId(String classId);

    List<Attendance> findByClassIdIn(Collection<String> classIds);

    List<Attendance> findByClassIdInAndDate(Collection<String> classIds, LocalDate date);

    List<Attendance> findByStudentIdOrderByDateDescSessionNumberDesc(String studentId);

    List<Attendance> findByStudentIdAndSubjectIdOrderByDateDescSessionNumberDesc(String studentId, String subjectId);

    List<Attendance> findByStudentIdAndDateBetweenOrderByDateAscSessionNumberAsc(
            String studentId, LocalDate startDate, LocalDate endDate);

    List<Attendance> findByDate(LocalDate date);

    List<Attendance> findByDateBetween(LocalDate startDate, LocalDate endDate);

    List<Attendance> findByQrSessionId(String qrSessionId);

    long countByDate(LocalDate date);

    long countByStudentId(String studentId);

    Page<Attendance> findByStudentIdOrderByDateDescSessionNumberDesc(String studentId, Pageable pageable);

    Page<Attendance> findByClassIdOrderByDateDescSessionNumberDesc(String classId, Pageable pageable);
}
