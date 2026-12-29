package com.sams.dto;

import com.sams.model.enums.AttendanceStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AttendanceMarkForm {

    @NotBlank(message = "Please select a class")
    private String classId;

    @NotBlank(message = "Please select a subject")
    private String subjectId;

    @NotNull(message = "Date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @Min(1)
    @Max(12)
    private int sessionNumber = 1;

    private List<AttendanceRowForm> rows = new ArrayList<>();

    public String getClassId() { return classId; }
    public void setClassId(String classId) { this.classId = classId; }
    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getSessionNumber() { return sessionNumber; }
    public void setSessionNumber(int sessionNumber) { this.sessionNumber = sessionNumber; }
    public List<AttendanceRowForm> getRows() { return rows; }
    public void setRows(List<AttendanceRowForm> rows) { this.rows = rows != null ? rows : new ArrayList<>(); }

    public static class AttendanceRowForm {
        private String studentId;
        private String rollNumber;
        private String studentName;
        private AttendanceStatus status = AttendanceStatus.PRESENT;
        private String remarks;
        private boolean approvedLeave;
        private boolean alreadyMarked;

        public String getStudentId() { return studentId; }
        public void setStudentId(String studentId) { this.studentId = studentId; }
        public String getRollNumber() { return rollNumber; }
        public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public AttendanceStatus getStatus() { return status; }
        public void setStatus(AttendanceStatus status) { this.status = status; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
        public boolean isApprovedLeave() { return approvedLeave; }
        public void setApprovedLeave(boolean approvedLeave) { this.approvedLeave = approvedLeave; }
        public boolean isAlreadyMarked() { return alreadyMarked; }
        public void setAlreadyMarked(boolean alreadyMarked) { this.alreadyMarked = alreadyMarked; }
    }
}
