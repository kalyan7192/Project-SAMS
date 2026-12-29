package com.sams.repository;

import com.sams.model.LeaveRequest;
import com.sams.model.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

public interface LeaveRequestRepository extends MongoRepository<LeaveRequest, String> {
    List<LeaveRequest> findByStudentIdAndStatus(String studentId, LeaveStatus status);
    List<LeaveRequest> findByStudentIdOrderByCreatedAtDesc(String studentId);
    Page<LeaveRequest> findByStudentIdOrderByCreatedAtDesc(String studentId, Pageable pageable);
    Page<LeaveRequest> findByClassIdInOrderByCreatedAtDesc(Collection<String> classIds, Pageable pageable);
    Page<LeaveRequest> findByClassIdInAndStatusOrderByCreatedAtDesc(Collection<String> classIds, LeaveStatus status, Pageable pageable);
    Page<LeaveRequest> findByStatusOrderByCreatedAtDesc(LeaveStatus status, Pageable pageable);
    Page<LeaveRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(LeaveStatus status);
    long countByClassIdInAndStatus(Collection<String> classIds, LeaveStatus status);
    long countByStudentIdAndStatus(String studentId, LeaveStatus status);
    List<LeaveRequest> findByStatusAndClassIdIn(LeaveStatus status, Collection<String> classIds);
}
