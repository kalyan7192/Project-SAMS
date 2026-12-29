package com.sams.dto;

import java.util.ArrayList;
import java.util.List;

public class DashboardStatsDto {
    private long totalStudents;
    private long totalTeachers;
    private long totalClasses;
    private long totalSubjects;
    private long pendingLeaves;
    private long activeQrSessions;
    private long lowAttendanceCount;
    private long todayPresent;
    private long todayLate;
    private long todayAbsent;
    private long todayTotal;
    private double overallAttendancePercent;
    private double lowThreshold;
    private List<DailyTrendPoint> trendPoints = new ArrayList<>();
    private List<ClassAttendanceMetric> classMetrics = new ArrayList<>();

    public long getTotalStudents() { return totalStudents; }
    public void setTotalStudents(long totalStudents) { this.totalStudents = totalStudents; }
    public long getTotalTeachers() { return totalTeachers; }
    public void setTotalTeachers(long totalTeachers) { this.totalTeachers = totalTeachers; }
    public long getTotalClasses() { return totalClasses; }
    public void setTotalClasses(long totalClasses) { this.totalClasses = totalClasses; }
    public long getTotalSubjects() { return totalSubjects; }
    public void setTotalSubjects(long totalSubjects) { this.totalSubjects = totalSubjects; }
    public long getPendingLeaves() { return pendingLeaves; }
    public void setPendingLeaves(long pendingLeaves) { this.pendingLeaves = pendingLeaves; }
    public long getActiveQrSessions() { return activeQrSessions; }
    public void setActiveQrSessions(long activeQrSessions) { this.activeQrSessions = activeQrSessions; }
    public long getLowAttendanceCount() { return lowAttendanceCount; }
    public void setLowAttendanceCount(long lowAttendanceCount) { this.lowAttendanceCount = lowAttendanceCount; }
    public long getTodayPresent() { return todayPresent; }
    public void setTodayPresent(long todayPresent) { this.todayPresent = todayPresent; }
    public long getTodayLate() { return todayLate; }
    public void setTodayLate(long todayLate) { this.todayLate = todayLate; }
    public long getTodayAbsent() { return todayAbsent; }
    public void setTodayAbsent(long todayAbsent) { this.todayAbsent = todayAbsent; }
    public long getTodayTotal() { return todayTotal; }
    public void setTodayTotal(long todayTotal) { this.todayTotal = todayTotal; }
    public double getOverallAttendancePercent() { return overallAttendancePercent; }
    public void setOverallAttendancePercent(double overallAttendancePercent) { this.overallAttendancePercent = overallAttendancePercent; }
    public double getLowThreshold() { return lowThreshold; }
    public void setLowThreshold(double lowThreshold) { this.lowThreshold = lowThreshold; }
    public List<DailyTrendPoint> getTrendPoints() { return trendPoints; }
    public void setTrendPoints(List<DailyTrendPoint> trendPoints) { this.trendPoints = trendPoints; }
    public List<ClassAttendanceMetric> getClassMetrics() { return classMetrics; }
    public void setClassMetrics(List<ClassAttendanceMetric> classMetrics) { this.classMetrics = classMetrics; }

    public record DailyTrendPoint(String label, String date, long present, long late, long absent, double percentage) {}
    public record ClassAttendanceMetric(String id, String label, double percentage, long attended, long conducted) {}
}
