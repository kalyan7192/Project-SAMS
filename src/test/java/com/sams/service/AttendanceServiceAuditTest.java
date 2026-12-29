package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.dto.AttendanceEditForm;
import com.sams.dto.AttendanceMarkForm;
import com.sams.exception.BusinessRuleException;
import com.sams.model.*;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.Role;
import com.sams.repository.*;
import com.sams.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceAuditTest {

    @Mock private AttendanceRepository attendanceRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private TeacherRepository teacherRepository;
    @Mock private LeaveRequestRepository leaveRequestRepository;
    @Mock private HolidayService holidayService;
    @Mock private LowAttendanceAlertService lowAttendanceAlertService;
    @Mock private NotificationService notificationService;
    @Mock private ActivityLogService activityLogService;
    @Mock private AccessControlService accessControlService;
    @Mock private MongoTemplate mongoTemplate;

    private AttendanceService service;
    private CustomUserDetails adminUser;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        service = new AttendanceService(attendanceRepository, studentRepository, subjectRepository,
                teacherRepository, leaveRequestRepository, holidayService,
                new AttendanceCalculationService(props), lowAttendanceAlertService,
                notificationService, activityLogService, accessControlService, mongoTemplate, props);

        User a = new User();
        a.setId("u-admin"); a.setUsername("admin"); a.setFullName("Admin");
        a.setRole(Role.ADMIN); a.setPasswordHash("x"); a.setEnabled(true);
        adminUser = new CustomUserDetails(a);
    }

    @Test
    void blocksMarkingAttendanceOnHoliday() {
        LocalDate holidayDate = LocalDate.of(2026, 1, 26);
        Holiday h = new Holiday();
        h.setDate(holidayDate); h.setName("Republic Day");
        when(holidayService.isHoliday(holidayDate)).thenReturn(true);
        when(holidayService.getByDate(holidayDate)).thenReturn(h);

        AttendanceMarkForm form = new AttendanceMarkForm();
        form.setClassId("c1"); form.setSubjectId("s1"); form.setDate(holidayDate);

        assertThrows(BusinessRuleException.class, () -> service.saveBulkAttendance(adminUser, form));
    }

    @Test
    void editingAttendanceAppendsAuditHistoryAndLogsActivity() {
        Attendance existing = new Attendance();
        existing.setId("att-1"); existing.setStudentId("st-1"); existing.setClassId("c1");
        existing.setSubjectId("sub-1"); existing.setDate(LocalDate.of(2026, 3, 10));
        existing.setSessionNumber(1); existing.setStatus(AttendanceStatus.ABSENT);

        Student st = new Student();
        st.setId("st-1"); st.setUserId("u-st1");

        when(attendanceRepository.findById("att-1")).thenReturn(Optional.of(existing));
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studentRepository.findById("st-1")).thenReturn(Optional.of(st));
        when(subjectRepository.findById("sub-1")).thenReturn(Optional.empty());

        AttendanceEditForm editForm = new AttendanceEditForm();
        editForm.setStatus(AttendanceStatus.LATE);
        editForm.setReason("Student entered with HOD permission");

        Attendance updated = service.editAttendance("att-1", adminUser, editForm);
        assertEquals(AttendanceStatus.LATE, updated.getStatus());
        assertEquals(1, updated.getHistory().size());
        assertEquals(AttendanceStatus.ABSENT, updated.getHistory().get(0).getPreviousStatus());
        assertEquals(AttendanceStatus.LATE, updated.getHistory().get(0).getNewStatus());
        assertEquals("admin", updated.getHistory().get(0).getChangedByUsername());
        verify(activityLogService).log(eq("ATTENDANCE_EDITED"), eq("ATTENDANCE"), eq("att-1"), any());
        verify(notificationService).create(eq("u-st1"), any(), any(), any(), eq("ATTENDANCE"), eq("att-1"), any());
    }
}
