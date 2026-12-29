package com.sams.repository;

import com.sams.model.QrSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QrSessionRepository extends MongoRepository<QrSession, String> {
    Optional<QrSession> findByTokenHash(String tokenHash);
    Optional<QrSession> findByShortCodeIgnoreCaseAndActiveTrue(String shortCode);
    List<QrSession> findAllByOrderByCreatedAtDesc();
    List<QrSession> findByTeacherIdOrderByCreatedAtDesc(String teacherId);
    List<QrSession> findByClassIdInOrderByCreatedAtDesc(Collection<String> classIds);
    long countByActiveTrueAndExpiresAtAfter(Instant now);
    long countByTeacherIdAndActiveTrueAndExpiresAtAfter(String teacherId, Instant now);
}
