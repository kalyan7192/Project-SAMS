package com.sams.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CalendarDayDto {
    private LocalDate date;
    private int dayOfMonth;
    private boolean currentMonth;
    private boolean today;
    private boolean weekend;
    private boolean holiday;
    private String holidayName;
    private boolean approvedLeave;
    private long presentCount;
    private long lateCount;
    private long absentCount;
    private String badgeType; // HOLIDAY, LEAVE, PRESENT, LATE, ABSENT, MIXED, NONE
    private List<String> details = new ArrayList<>();

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getDayOfMonth() { return dayOfMonth; }
    public void setDayOfMonth(int dayOfMonth) { this.dayOfMonth = dayOfMonth; }
    public boolean isCurrentMonth() { return currentMonth; }
    public void setCurrentMonth(boolean currentMonth) { this.currentMonth = currentMonth; }
    public boolean isToday() { return today; }
    public void setToday(boolean today) { this.today = today; }
    public boolean isWeekend() { return weekend; }
    public void setWeekend(boolean weekend) { this.weekend = weekend; }
    public boolean isHoliday() { return holiday; }
    public void setHoliday(boolean holiday) { this.holiday = holiday; }
    public String getHolidayName() { return holidayName; }
    public void setHolidayName(String holidayName) { this.holidayName = holidayName; }
    public boolean isApprovedLeave() { return approvedLeave; }
    public void setApprovedLeave(boolean approvedLeave) { this.approvedLeave = approvedLeave; }
    public long getPresentCount() { return presentCount; }
    public void setPresentCount(long presentCount) { this.presentCount = presentCount; }
    public long getLateCount() { return lateCount; }
    public void setLateCount(long lateCount) { this.lateCount = lateCount; }
    public long getAbsentCount() { return absentCount; }
    public void setAbsentCount(long absentCount) { this.absentCount = absentCount; }
    public String getBadgeType() { return badgeType; }
    public void setBadgeType(String badgeType) { this.badgeType = badgeType; }
    public List<String> getDetails() { return details; }
    public void setDetails(List<String> details) { this.details = details != null ? details : new ArrayList<>(); }
}
