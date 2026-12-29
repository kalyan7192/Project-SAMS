package com.sams.dto;

import com.sams.model.enums.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AttendanceEditForm {

    @NotNull(message = "Status is required")
    private AttendanceStatus status;

    @NotBlank(message = "Reason for edit is required for the audit log")
    @Size(min = 3, max = 300, message = "Reason must be between 3 and 300 characters")
    private String reason;

    @Size(max = 250)
    private String remarks;

    public AttendanceStatus getStatus() { return status; }
    public void setStatus(AttendanceStatus status) { this.status = status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
