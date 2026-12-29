package com.sams.model.embedded;

import com.sams.model.enums.AttendanceSource;
import com.sams.model.enums.AttendanceStatus;

import java.time.Instant;

public class AttendanceHistoryEntry {

    private AttendanceStatus previousStatus;
    private AttendanceStatus newStatus;
    private String changedByUserId;
    private String changedByUsername;
    private Instant changedAt;
    private String reason;
    private AttendanceSource source;

    public AttendanceHistoryEntry() {
    }

    public AttendanceHistoryEntry(AttendanceStatus previousStatus,
                                  AttendanceStatus newStatus,
                                  String changedByUserId,
                                  String changedByUsername,
                                  Instant changedAt,
                                  String reason,
                                  AttendanceSource source) {
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.changedByUserId = changedByUserId;
        this.changedByUsername = changedByUsername;
        this.changedAt = changedAt;
        this.reason = reason;
        this.source = source;
    }

    public AttendanceStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(AttendanceStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public AttendanceStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(AttendanceStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getChangedByUserId() {
        return changedByUserId;
    }

    public void setChangedByUserId(String changedByUserId) {
        this.changedByUserId = changedByUserId;
    }

    public String getChangedByUsername() {
        return changedByUsername;
    }

    public void setChangedByUsername(String changedByUsername) {
        this.changedByUsername = changedByUsername;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public AttendanceSource getSource() {
        return source;
    }

    public void setSource(AttendanceSource source) {
        this.source = source;
    }
}
