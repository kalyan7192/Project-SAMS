package com.sams.dto;

import com.sams.model.enums.LeaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LeaveReviewForm {

    @NotNull(message = "Decision is required")
    private LeaveStatus decision;

    @Size(max = 300)
    private String reviewRemarks;

    public LeaveStatus getDecision() { return decision; }
    public void setDecision(LeaveStatus decision) { this.decision = decision; }
    public String getReviewRemarks() { return reviewRemarks; }
    public void setReviewRemarks(String reviewRemarks) { this.reviewRemarks = reviewRemarks; }
}
