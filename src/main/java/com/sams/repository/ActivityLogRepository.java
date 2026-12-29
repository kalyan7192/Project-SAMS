package com.sams.repository;

import com.sams.model.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ActivityLogRepository extends MongoRepository<ActivityLog, String> {
    List<ActivityLog> findTop10ByOrderByTimestampDesc();
    Page<ActivityLog> findAllByOrderByTimestampDesc(Pageable pageable);
    Page<ActivityLog> findByEntityTypeOrderByTimestampDesc(String entityType, Pageable pageable);
    Page<ActivityLog> findByActorUsernameContainingIgnoreCaseOrActionContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrderByTimestampDesc(
            String actor, String action, String description, Pageable pageable);
    List<ActivityLog> findByEntityTypeAndEntityIdOrderByTimestampDesc(String entityType, String entityId);
}
