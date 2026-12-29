package com.sams.service;

import com.sams.model.ActivityLog;
import com.sams.repository.ActivityLogRepository;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    public ActivityLog log(String action, String entityType, String entityId, String description) {
        CustomUserDetails actor = SecurityUtils.getCurrentUser().orElse(null);
        ActivityLog entry = new ActivityLog(
                actor != null ? actor.getId() : null,
                actor != null ? actor.getUsername() : "system",
                actor != null ? actor.getRole().name() : "SYSTEM",
                action,
                entityType,
                entityId,
                description,
                Instant.now()
        );
        return activityLogRepository.save(entry);
    }

    public ActivityLog logAs(String userId, String username, String role,
                             String action, String entityType, String entityId, String description) {
        ActivityLog entry = new ActivityLog(
                userId, username, role, action, entityType, entityId, description, Instant.now()
        );
        return activityLogRepository.save(entry);
    }

    public List<ActivityLog> getRecentLogs() {
        return activityLogRepository.findTop10ByOrderByTimestampDesc();
    }

    public Page<ActivityLog> searchLogs(String query, String entityType, Pageable pageable) {
        if (query != null && !query.isBlank()) {
            String q = query.trim();
            return activityLogRepository
                    .findByActorUsernameContainingIgnoreCaseOrActionContainingIgnoreCaseOrDescriptionContainingIgnoreCaseOrderByTimestampDesc(
                            q, q, q, pageable);
        }
        if (entityType != null && !entityType.isBlank()) {
            return activityLogRepository.findByEntityTypeOrderByTimestampDesc(entityType.trim(), pageable);
        }
        return activityLogRepository.findAllByOrderByTimestampDesc(pageable);
    }

    public List<ActivityLog> getLogsForEntity(String entityType, String entityId) {
        return activityLogRepository.findByEntityTypeAndEntityIdOrderByTimestampDesc(entityType, entityId);
    }
}
