package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.dto.AttendanceSummaryDto;
import com.sams.model.Attendance;
import com.sams.model.LeaveRequest;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.LeaveStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceCalculationServiceTest {

    private AttendanceCalculationService service;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getAttendance().setLowThreshold(75.0);
        service = new AttendanceCalculationService(props);
    }

    @Test
    void calculatesPresentPlusLateDividedByConducted() {
        LocalDate base = LocalDate.of(2026, 3, 1);
        List<Attendance> records = List.of(
                att("s1", "sub1", base, AttendanceStatus.PRESENT),
                att("s1", "sub1", base.plusDays(1), AttendanceStatus.LATE),
                att("s1", "sub1", base.plusDays(2), AttendanceStatus.PRESENT),
                att("s1", "sub1", base.plusDays(3), AttendanceStatus.ABSENT)
        );

        AttendanceSummaryDto sum = service.calculateForStudent(records, List.of(), Set.of());
        assertEquals(4, sum.getConductedSessions());
        assertEquals(2, sum.getPresentCount());
        assertEquals(1, sum.getLateCount());
        assertEquals(1, sum.getAbsentCount());
        assertEquals(3, sum.getAttendedCount());
        assertEquals(75.0, sum.getPercentage());
        assertTrue(sum.isHasConductedSessions());
        assertFalse(sum.isLowAttendance());
    }

    @Test
    void excludesHolidaysAndApprovedLeavesFromDenominator() {
        LocalDate d1 = LocalDate.of(2026, 3, 1);
        LocalDate d2 = LocalDate.of(2026, 3, 2); // Holiday
        LocalDate d3 = LocalDate.of(2026, 3, 3); // Approved full-day leave
        LocalDate d4 = LocalDate.of(2026, 3, 4); // Approved leave for OTHER subject only
        LocalDate d5 = LocalDate.of(2026, 3, 5);

        List<Attendance> records = List.of(
                att("s1", "sub1", d1, AttendanceStatus.PRESENT),
                att("s1", "sub1", d2, AttendanceStatus.ABSENT),
                att("s1", "sub1", d3, AttendanceStatus.ABSENT),
                att("s1", "sub1", d4, AttendanceStatus.ABSENT),
                att("s1", "sub1", d5, AttendanceStatus.LATE)
        );

        LeaveRequest fullDayLeave = leave("s1", null, d3, d3, LeaveStatus.APPROVED);
        LeaveRequest otherSubLeave = leave("s1", "sub2", d4, d4, LeaveStatus.APPROVED);

        AttendanceSummaryDto sum = service.calculateForStudent(
                records, List.of(fullDayLeave, otherSubLeave), Set.of(d2));

        assertEquals(5, sum.getTotalRecordedSessions());
        assertEquals(1, sum.getHolidaySessionsExcluded());
        assertEquals(1, sum.getApprovedLeaveSessions());
        assertEquals(3, sum.getConductedSessions());
        assertEquals(2, sum.getAttendedCount());
        assertEquals(66.7, sum.getPercentage());
        assertTrue(sum.isLowAttendance());
    }

    @Test
    void handlesZeroConductedSessionsWithoutDivideByZero() {
        LocalDate d1 = LocalDate.of(2026, 3, 1);
        List<Attendance> records = List.of(att("s1", "sub1", d1, AttendanceStatus.ABSENT));

        AttendanceSummaryDto sum = service.calculateForStudent(records, List.of(), Set.of(d1));
        assertEquals(0, sum.getConductedSessions());
        assertEquals(0.0, sum.getPercentage());
        assertFalse(sum.isHasConductedSessions());
        assertFalse(sum.isLowAttendance());
    }

    @Test
    void handlesEmptyRecordsList() {
        AttendanceSummaryDto sum = service.calculateForStudent(List.of(), List.of(), Set.of());
        assertFalse(sum.isHasConductedSessions());
        assertEquals(0.0, sum.getPercentage());
    }

    @Test
    void calculatesAggregateAcrossMultipleStudents() {
        LocalDate d1 = LocalDate.of(2026, 3, 1);
        LocalDate d2 = LocalDate.of(2026, 3, 2);
        List<Attendance> records = List.of(
                att("s1", "sub1", d1, AttendanceStatus.PRESENT),
                att("s1", "sub1", d2, AttendanceStatus.ABSENT), // covered by approved leave
                att("s2", "sub1", d1, AttendanceStatus.ABSENT),
                att("s2", "sub1", d2, AttendanceStatus.LATE)
        );
        LeaveRequest s1Leave = leave("s1", null, d2, d2, LeaveStatus.APPROVED);

        AttendanceSummaryDto agg = service.calculateAggregate(records, List.of(s1Leave), Set.of());
        assertEquals(3, agg.getConductedSessions());
        assertEquals(1, agg.getApprovedLeaveSessions());
        assertEquals(2, agg.getAttendedCount());
        assertEquals(66.7, agg.getPercentage());
    }

    private Attendance att(String studentId, String subjectId, LocalDate date, AttendanceStatus status) {
        Attendance a = new Attendance();
        a.setStudentId(studentId);
        a.setSubjectId(subjectId);
        a.setDate(date);
        a.setStatus(status);
        return a;
    }

    private LeaveRequest leave(String studentId, String subjectId, LocalDate start, LocalDate end, LeaveStatus status) {
        LeaveRequest lr = new LeaveRequest();
        lr.setStudentId(studentId);
        lr.setSubjectId(subjectId);
        lr.setStartDate(start);
        lr.setEndDate(end);
        lr.setStatus(status);
        return lr;
    }
}
