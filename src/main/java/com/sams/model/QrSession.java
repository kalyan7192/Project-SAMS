package com.sams.model;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "qr_sessions")
public class QrSession {

    @Id
    private String id;

    private String classId;
    private String subjectId;
    private String teacherId;
    private String createdByUserId;
    private String createdByUsername;
    private LocalDate date;
    private int sessionNumber = 1;
    private String tokenHash;
    private String shortCode; // Optional 6-8 char human-friendly code stored hashed or matched via session
    private Instant createdAt;
    private Instant expiresAt;
    private int durationMinutes;
    private int lateAfterMinutes = 0; // 0 means always PRESENT within expiry window
    private boolean active = true;
    private Instant closedAt;
    private String closedByUsername;
    private List<String> scannedStudentIds = new ArrayList<>();
    private int scanCount = 0;

    @CreatedDate
    private Instant auditCreatedAt;

    @LastModifiedDate
    private Instant updatedAt;

    public QrSession() {
    }

    public boolean isExpired(Instant now) {
        return expiresAt != null && !now.isBefore(expiresAt);
    }

    public boolean isCurrentlyOpen(Instant now) {
        return active && !isExpired(now);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getClassId() {
        return classId;
    }

    public void setClassId(String classId) {
        this.classId = classId;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(String subjectId) {
        this.subjectId = subjectId;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    public String getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(String createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    public String getCreatedByUsername() {
        return createdByUsername;
    }

    public void setCreatedByUsername(String createdByUsername) {
        this.createdByUsername = createdByUsername;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int getSessionNumber() {
        return sessionNumber;
    }

    public void setSessionNumber(int sessionNumber) {
        this.sessionNumber = sessionNumber;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public int getLateAfterMinutes() {
        return lateAfterMinutes;
    }

    public void setLateAfterMinutes(int lateAfterMinutes) {
        this.lateAfterMinutes = lateAfterMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }

    public String getClosedByUsername() {
        return closedByUsername;
    }

    public void setClosedByUsername(String closedByUsername) {
        this.closedByUsername = closedByUsername;
    }

    public List<String> getScannedStudentIds() {
        return scannedStudentIds;
    }

    public void setScannedStudentIds(List<String> scannedStudentIds) {
        this.scannedStudentIds = scannedStudentIds != null ? scannedStudentIds : new ArrayList<>();
    }

    public int getScanCount() {
        return scanCount;
    }

    public void setScanCount(int scanCount) {
        this.scanCount = scanCount;
    }

    public Instant getAuditCreatedAt() {
        return auditCreatedAt;
    }

    public void setAuditCreatedAt(Instant auditCreatedAt) {
        this.auditCreatedAt = auditCreatedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
