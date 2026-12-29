package com.sams.model;

import com.sams.model.embedded.AttendanceHistoryEntry;
import com.sams.model.enums.AttendanceSource;
import com.sams.model.enums.AttendanceStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "attendance")
public class Attendance {

    @Id
    private String id;

    private String studentId;
    private String classId;
    private String subjectId;
    private String teacherId;
    private LocalDate date;
    private int sessionNumber = 1;
    private AttendanceStatus status;
    private String remarks;
    private AttendanceSource source = AttendanceSource.MANUAL;
    private String qrSessionId;
    private String markedByUserId;
    private String markedByUsername;
    private Instant markedAt;
    private String updatedByUserId;
    private String updatedByUsername;
    private List<AttendanceHistoryEntry> history = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public Attendance() {
    }

    public void addHistoryEntry(AttendanceHistoryEntry entry) {
        if (this.history == null) {
            this.history = new ArrayList<>();
        }
        this.history.add(entry);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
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

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public AttendanceSource getSource() {
        return source;
    }

    public void setSource(AttendanceSource source) {
        this.source = source;
    }

    public String getQrSessionId() {
        return qrSessionId;
    }

    public void setQrSessionId(String qrSessionId) {
        this.qrSessionId = qrSessionId;
    }

    public String getMarkedByUserId() {
        return markedByUserId;
    }

    public void setMarkedByUserId(String markedByUserId) {
        this.markedByUserId = markedByUserId;
    }

    public String getMarkedByUsername() {
        return markedByUsername;
    }

    public void setMarkedByUsername(String markedByUsername) {
        this.markedByUsername = markedByUsername;
    }

    public Instant getMarkedAt() {
        return markedAt;
    }

    public void setMarkedAt(Instant markedAt) {
        this.markedAt = markedAt;
    }

    public String getUpdatedByUserId() {
        return updatedByUserId;
    }

    public void setUpdatedByUserId(String updatedByUserId) {
        this.updatedByUserId = updatedByUserId;
    }

    public String getUpdatedByUsername() {
        return updatedByUsername;
    }

    public void setUpdatedByUsername(String updatedByUsername) {
        this.updatedByUsername = updatedByUsername;
    }

    public List<AttendanceHistoryEntry> getHistory() {
        return history;
    }

    public void setHistory(List<AttendanceHistoryEntry> history) {
        this.history = history != null ? history : new ArrayList<>();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
