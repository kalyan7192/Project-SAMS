package com.sams.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class QrSessionCreateForm {

    @NotBlank(message = "Please select a class")
    private String classId;

    @NotBlank(message = "Please select a subject")
    private String subjectId;

    @NotNull(message = "Session date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @Min(1)
    @Max(12)
    private int sessionNumber = 1;

    @Min(value = 1, message = "Duration must be at least 1 minute")
    @Max(value = 30, message = "Duration cannot exceed 30 minutes")
    private int durationMinutes = 5;

    @Min(value = 0, message = "Late threshold cannot be negative")
    @Max(value = 30, message = "Late threshold cannot exceed 30 minutes")
    private int lateAfterMinutes = 0;

    public String getClassId() { return classId; }
    public void setClassId(String classId) { this.classId = classId; }
    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getSessionNumber() { return sessionNumber; }
    public void setSessionNumber(int sessionNumber) { this.sessionNumber = sessionNumber; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public int getLateAfterMinutes() { return lateAfterMinutes; }
    public void setLateAfterMinutes(int lateAfterMinutes) { this.lateAfterMinutes = lateAfterMinutes; }
}
