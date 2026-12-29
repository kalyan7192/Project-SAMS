package com.sams.repository;

import com.sams.model.Notification;
import com.sams.model.enums.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Page<Notification> findByRecipientUserIdOrderByCreatedAtDesc(String recipientUserId, Pageable pageable);
    Page<Notification> findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(String recipientUserId, Pageable pageable);
    List<Notification> findTop5ByRecipientUserIdOrderByCreatedAtDesc(String recipientUserId);
    List<Notification> findByRecipientUserIdAndReadFalse(String recipientUserId);
    long countByRecipientUserIdAndReadFalse(String recipientUserId);
    boolean existsByRecipientUserIdAndTypeAndReferenceIdAndCreatedAtAfter(
            String recipientUserId, NotificationType type, String referenceId, Instant after);
}
