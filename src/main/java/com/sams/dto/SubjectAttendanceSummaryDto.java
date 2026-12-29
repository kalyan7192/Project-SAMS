package com.sams.dto;

public class SubjectAttendanceSummaryDto {

    private String subjectId;
    private String subjectCode;
    private String subjectName;
    private AttendanceSummaryDto summary;

    public SubjectAttendanceSummaryDto() {
    }

    public SubjectAttendanceSummaryDto(String subjectId, String subjectCode, String subjectName, AttendanceSummaryDto summary) {
        this.subjectId = subjectId;
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        this.summary = summary;
    }

    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }
    public String getSubjectCode() { return subjectCode; }
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public AttendanceSummaryDto getSummary() { return summary; }
    public void setSummary(AttendanceSummaryDto summary) { this.summary = summary; }
}
