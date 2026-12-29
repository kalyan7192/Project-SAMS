package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.dto.AttendanceSummaryDto;
import com.sams.model.Attendance;
import com.sams.model.LeaveRequest;
import com.sams.model.enums.AttendanceStatus;
import com.sams.util.DateTimeUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Single source of truth for SAMS attendance percentage calculations.
 *
 * Rules:
 * 1. Formula: percentage = ((PRESENT + LATE) / conductedSessions) * 100
 * 2. Holidays: Any session whose date is in the holidays set is excluded from conductedSessions.
 * 3. Approved Leave: Any session covered by an APPROVED leave request for that student
 *    is excluded from that student's conductedSessions denominator and tracked separately
 *    under approvedLeaveSessions.
 * 4. If conductedSessions == 0, percentage is 0.0 and hasConductedSessions is false
 *    (no division-by-zero).
 */
@Service
public class AttendanceCalculationService {

    private final AppProperties appProperties;

    public AttendanceCalculationService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public double getLowThreshold() {
        return appProperties.getAttendance().getLowThreshold();
    }

    public AttendanceSummaryDto calculateForStudent(Collection<Attendance> records,
                                                    Collection<LeaveRequest> approvedLeaves,
                                                    Set<LocalDate> holidayDates) {
        AttendanceSummaryDto summary = new AttendanceSummaryDto();
        if (records == null || records.isEmpty()) {
            summary.setHasConductedSessions(false);
            summary.setLowAttendance(false);
            return summary;
        }

        long totalRecorded = 0;
        long conducted = 0;
        long present = 0;
        long late = 0;
        long absent = 0;
        long approvedLeaveSessions = 0;
        long holidayExcluded = 0;

        for (Attendance record : records) {
            if (record == null || record.getDate() == null || record.getStatus() == null) {
                continue;
            }
            totalRecorded++;

            // Exclude holidays
            if (holidayDates != null && holidayDates.contains(record.getDate())) {
                holidayExcluded++;
                continue;
            }

            // Exclude sessions covered by an approved leave request for this student
            if (isCoveredByApprovedLeave(record, approvedLeaves)) {
                approvedLeaveSessions++;
                continue;
            }

            conducted++;
            if (record.getStatus() == AttendanceStatus.PRESENT) {
                present++;
            } else if (record.getStatus() == AttendanceStatus.LATE) {
                late++;
            } else if (record.getStatus() == AttendanceStatus.ABSENT) {
                absent++;
            }
        }

        summary.setTotalRecordedSessions(totalRecorded);
        summary.setConductedSessions(conducted);
        summary.setPresentCount(present);
        summary.setLateCount(late);
        summary.setAbsentCount(absent);
        summary.setApprovedLeaveSessions(approvedLeaveSessions);
        summary.setHolidaySessionsExcluded(holidayExcluded);

        if (conducted > 0) {
            double pct = ((double) (present + late) / conducted) * 100.0;
            summary.setPercentage(DateTimeUtil.roundOneDecimal(pct));
            summary.setHasConductedSessions(true);
            summary.setLowAttendance(summary.getPercentage() < getLowThreshold());
        } else {
            summary.setPercentage(0.0);
            summary.setHasConductedSessions(false);
            summary.setLowAttendance(false);
        }
        return summary;
    }

    public AttendanceSummaryDto calculateAggregate(Collection<Attendance> records,
                                                   List<LeaveRequest> allApprovedLeaves,
                                                   Set<LocalDate> holidayDates) {
        AttendanceSummaryDto summary = new AttendanceSummaryDto();
        if (records == null || records.isEmpty()) {
            return summary;
        }

        long totalRecorded = 0;
        long conducted = 0;
        long present = 0;
        long late = 0;
        long absent = 0;
        long approvedLeaveSessions = 0;
        long holidayExcluded = 0;

        for (Attendance record : records) {
            if (record == null || record.getDate() == null || record.getStatus() == null) {
                continue;
            }
            totalRecorded++;

            if (holidayDates != null && holidayDates.contains(record.getDate())) {
                holidayExcluded++;
                continue;
            }

            boolean onLeave = allApprovedLeaves != null && allApprovedLeaves.stream()
                    .anyMatch(l -> record.getStudentId().equals(l.getStudentId())
                            && l.covers(record.getDate(), record.getSubjectId()));
            if (onLeave) {
                approvedLeaveSessions++;
                continue;
            }

            conducted++;
            if (record.getStatus() == AttendanceStatus.PRESENT) {
                present++;
            } else if (record.getStatus() == AttendanceStatus.LATE) {
                late++;
            } else if (record.getStatus() == AttendanceStatus.ABSENT) {
                absent++;
            }
        }

        summary.setTotalRecordedSessions(totalRecorded);
        summary.setConductedSessions(conducted);
        summary.setPresentCount(present);
        summary.setLateCount(late);
        summary.setAbsentCount(absent);
        summary.setApprovedLeaveSessions(approvedLeaveSessions);
        summary.setHolidaySessionsExcluded(holidayExcluded);

        if (conducted > 0) {
            double pct = ((double) (present + late) / conducted) * 100.0;
            summary.setPercentage(DateTimeUtil.roundOneDecimal(pct));
            summary.setHasConductedSessions(true);
            summary.setLowAttendance(summary.getPercentage() < getLowThreshold());
        }
        return summary;
    }

    public boolean isCoveredByApprovedLeave(Attendance record, Collection<LeaveRequest> approvedLeaves) {
        if (approvedLeaves == null || approvedLeaves.isEmpty()) {
            return false;
        }
        for (LeaveRequest leave : approvedLeaves) {
            if (leave.covers(record.getDate(), record.getSubjectId())) {
                return true;
            }
        }
        return false;
    }

    public boolean isDateCoveredByApprovedLeave(LocalDate date, String subjectId, Collection<LeaveRequest> approvedLeaves) {
        if (approvedLeaves == null || approvedLeaves.isEmpty()) {
            return false;
        }
        for (LeaveRequest leave : approvedLeaves) {
            if (leave.covers(date, subjectId)) {
                return true;
            }
        }
        return false;
    }
}
