package com.sams.dto;

public class AttendanceSummaryDto {

    private long totalRecordedSessions;
    private long conductedSessions;
    private long presentCount;
    private long lateCount;
    private long absentCount;
    private long approvedLeaveSessions;
    private long holidaySessionsExcluded;
    private double percentage;
    private boolean hasConductedSessions;
    private boolean lowAttendance;

    public long getAttendedCount() {
        return presentCount + lateCount;
    }

    public long getTotalRecordedSessions() { return totalRecordedSessions; }
    public void setTotalRecordedSessions(long totalRecordedSessions) { this.totalRecordedSessions = totalRecordedSessions; }
    public long getConductedSessions() { return conductedSessions; }
    public void setConductedSessions(long conductedSessions) { this.conductedSessions = conductedSessions; }
    public long getPresentCount() { return presentCount; }
    public void setPresentCount(long presentCount) { this.presentCount = presentCount; }
    public long getLateCount() { return lateCount; }
    public void setLateCount(long lateCount) { this.lateCount = lateCount; }
    public long getAbsentCount() { return absentCount; }
    public void setAbsentCount(long absentCount) { this.absentCount = absentCount; }
    public long getApprovedLeaveSessions() { return approvedLeaveSessions; }
    public void setApprovedLeaveSessions(long approvedLeaveSessions) { this.approvedLeaveSessions = approvedLeaveSessions; }
    public long getHolidaySessionsExcluded() { return holidaySessionsExcluded; }
    public void setHolidaySessionsExcluded(long holidaySessionsExcluded) { this.holidaySessionsExcluded = holidaySessionsExcluded; }
    public double getPercentage() { return percentage; }
    public void setPercentage(double percentage) { this.percentage = percentage; }
    public boolean isHasConductedSessions() { return hasConductedSessions; }
    public void setHasConductedSessions(boolean hasConductedSessions) { this.hasConductedSessions = hasConductedSessions; }
    public boolean isLowAttendance() { return lowAttendance; }
    public void setLowAttendance(boolean lowAttendance) { this.lowAttendance = lowAttendance; }
}
