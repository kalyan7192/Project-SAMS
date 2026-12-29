package com.sams.service;

import com.sams.exception.ResourceNotFoundException;
import com.sams.model.Notification;
import com.sams.model.User;
import com.sams.model.enums.NotificationType;
import com.sams.model.enums.Role;
import com.sams.repository.NotificationRepository;
import com.sams.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    public Notification create(String recipientUserId,
                               String title,
                               String message,
                               NotificationType type,
                               String referenceType,
                               String referenceId,
                               String linkUrl) {
        if (recipientUserId == null || recipientUserId.isBlank()) {
            return null;
        }
        Notification n = new Notification();
        n.setRecipientUserId(recipientUserId);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setReferenceType(referenceType);
        n.setReferenceId(referenceId);
        n.setLinkUrl(linkUrl);
        n.setRead(false);
        n.setCreatedAt(Instant.now());
        return notificationRepository.save(n);
    }

    public Notification createIfNotRecentlySent(String recipientUserId,
                                                String title,
                                                String message,
                                                NotificationType type,
                                                String referenceType,
                                                String referenceId,
                                                String linkUrl,
                                                Duration cooldown) {
        if (recipientUserId == null || recipientUserId.isBlank()) {
            return null;
        }
        Instant threshold = Instant.now().minus(cooldown);
        if (notificationRepository.existsByRecipientUserIdAndTypeAndReferenceIdAndCreatedAtAfter(
                recipientUserId, type, referenceId, threshold)) {
            return null;
        }
        return create(recipientUserId, title, message, type, referenceType, referenceId, linkUrl);
    }

    public void notifyAdmins(String title, String message, NotificationType type,
                             String referenceType, String referenceId, String linkUrl) {
        List<User> admins = userRepository.findByRoleAndEnabledTrue(Role.ADMIN);
        for (User admin : admins) {
            create(admin.getId(), title, message, type, referenceType, referenceId, linkUrl);
        }
    }

    public long getUnreadCount(String userId) {
        if (userId == null || userId.isBlank()) {
            return 0;
        }
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    public Page<Notification> getForUser(String userId, boolean unreadOnly, Pageable pageable) {
        if (unreadOnly) {
            return notificationRepository.findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(userId, pageable);
        }
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    public List<Notification> getRecentForUser(String userId) {
        return notificationRepository.findTop5ByRecipientUserIdOrderByCreatedAtDesc(userId);
    }

    public void markAsRead(String notificationId, String userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getRecipientUserId().equals(userId)) {
            throw new AccessDeniedException("You cannot modify another user's notification");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
    }

    public int markAllAsRead(String userId) {
        List<Notification> unread = notificationRepository.findByRecipientUserIdAndReadFalse(userId);
        Instant now = Instant.now();
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(now);
        }
        if (!unread.isEmpty()) {
            notificationRepository.saveAll(unread);
        }
        return unread.size();
    }
}
