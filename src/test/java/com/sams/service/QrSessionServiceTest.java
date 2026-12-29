package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.dto.QrSessionCreateForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.*;
import com.sams.model.enums.AttendanceSource;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.Role;
import com.sams.repository.AttendanceRepository;
import com.sams.repository.QrSessionRepository;
import com.sams.repository.TeacherRepository;
import com.sams.security.CustomUserDetails;
import com.sams.util.QrCodeGenerator;
import com.sams.util.TokenUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QrSessionServiceTest {

    @Mock private QrSessionRepository qrSessionRepository;
    @Mock private AttendanceRepository attendanceRepository;
    @Mock private TeacherRepository teacherRepository;
    @Mock private HolidayService holidayService;
    @Mock private AccessControlService accessControlService;
    @Mock private ActivityLogService activityLogService;
    @Mock private LowAttendanceAlertService lowAttendanceAlertService;

    private QrSessionService qrSessionService;
    private CustomUserDetails teacherUser;
    private CustomUserDetails studentUser;
    private Student studentProfile;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getQr().setMaxDurationMinutes(30);
        props.setBaseUrl("http://localhost:8080");
        qrSessionService = new QrSessionService(
                qrSessionRepository, attendanceRepository, teacherRepository,
                holidayService, accessControlService, activityLogService,
                lowAttendanceAlertService, props);

        User t = new User();
        t.setId("u-teacher"); t.setUsername("prof.a"); t.setFullName("Prof A");
        t.setRole(Role.TEACHER); t.setPasswordHash("hash"); t.setEnabled(true);
        teacherUser = new CustomUserDetails(t);

        User s = new User();
        s.setId("u-student"); s.setUsername("stu.a"); s.setFullName("Stu A");
        s.setRole(Role.STUDENT); s.setPasswordHash("hash"); s.setEnabled(true);
        studentUser = new CustomUserDetails(s);

        studentProfile = new Student();
        studentProfile.setId("st-1"); studentProfile.setUserId("u-student");
        studentProfile.setRollNumber("CS001"); studentProfile.setClassId("cls-1");
        studentProfile.setActive(true);
    }

    @Test
    void createSessionStoresSha256HashNotPlaintextToken() {
        when(holidayService.isHoliday(any())).thenReturn(false);
        when(teacherRepository.findByUserId("u-teacher")).thenReturn(Optional.empty());
        when(qrSessionRepository.findByShortCodeIgnoreCaseAndActiveTrue(any())).thenReturn(Optional.empty());
        when(qrSessionRepository.save(any(QrSession.class))).thenAnswer(inv -> {
            QrSession qs = inv.getArgument(0);
            qs.setId("qr-1");
            return qs;
        });

        QrSessionCreateForm form = new QrSessionCreateForm();
        form.setClassId("cls-1"); form.setSubjectId("sub-1");
        form.setDate(LocalDate.now()); form.setDurationMinutes(5);

        QrSessionService.CreatedQrSession created = qrSessionService.createSession(teacherUser, form);
        assertNotEquals(created.rawToken(), created.session().getTokenHash());
        assertEquals(TokenUtil.sha256Hex(created.rawToken()), created.session().getTokenHash());
        assertTrue(created.session().isActive());
    }

    @Test
    void validQrCheckInMarksPresentAndGeneratesValidPng() {
        String rawToken = TokenUtil.generateSecureToken();
        QrSession qs = openSession(rawToken, "cls-1", 0, 5);

        when(qrSessionRepository.findByTokenHash(TokenUtil.sha256Hex(rawToken))).thenReturn(Optional.of(qs));
        when(holidayService.isHoliday(any())).thenReturn(false);
        when(accessControlService.requireStudentProfile(studentUser)).thenReturn(studentProfile);
        when(attendanceRepository.findByStudentIdAndClassIdAndSubjectIdAndDateAndSessionNumber(any(), any(), any(), any(), anyInt()))
                .thenReturn(Optional.empty());
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> {
            Attendance a = inv.getArgument(0);
            a.setId("att-1");
            return a;
        });

        Attendance saved = qrSessionService.checkInStudent(studentUser, rawToken);
        assertEquals(AttendanceStatus.PRESENT, saved.getStatus());
        assertEquals(AttendanceSource.QR, saved.getSource());
        assertEquals(1, qs.getScanCount());

        byte[] png = QrCodeGenerator.generatePng("http://localhost:8080/qr/check-in?token=" + rawToken, 250, 250);
        assertTrue(png.length > 100);
        assertEquals((byte) 0x89, png[0]);
        assertEquals((byte) 0x50, png[1]); // 'P'
        assertEquals((byte) 0x4E, png[2]); // 'N'
        assertEquals((byte) 0x47, png[3]); // 'G'
    }

    @Test
    void lateWindowMarksStudentLate() {
        String rawToken = TokenUtil.generateSecureToken();
        QrSession qs = openSession(rawToken, "cls-1", 1, 10);
        qs.setCreatedAt(Instant.now().minus(Duration.ofMinutes(3)));

        when(qrSessionRepository.findByTokenHash(TokenUtil.sha256Hex(rawToken))).thenReturn(Optional.of(qs));
        when(holidayService.isHoliday(any())).thenReturn(false);
        when(accessControlService.requireStudentProfile(studentUser)).thenReturn(studentProfile);
        when(attendanceRepository.findByStudentIdAndClassIdAndSubjectIdAndDateAndSessionNumber(any(), any(), any(), any(), anyInt()))
                .thenReturn(Optional.empty());
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));

        Attendance saved = qrSessionService.checkInStudent(studentUser, rawToken);
        assertEquals(AttendanceStatus.LATE, saved.getStatus());
    }

    @Test
    void expiredSessionIsRejected() {
        String rawToken = TokenUtil.generateSecureToken();
        QrSession qs = openSession(rawToken, "cls-1", 0, 5);
        qs.setExpiresAt(Instant.now().minusSeconds(10));
        when(qrSessionRepository.findByTokenHash(TokenUtil.sha256Hex(rawToken))).thenReturn(Optional.of(qs));

        assertThrows(BusinessRuleException.class, () -> qrSessionService.checkInStudent(studentUser, rawToken));
    }

    @Test
    void wrongClassStudentIsRejected() {
        String rawToken = TokenUtil.generateSecureToken();
        QrSession qs = openSession(rawToken, "cls-OTHER", 0, 5);
        when(qrSessionRepository.findByTokenHash(TokenUtil.sha256Hex(rawToken))).thenReturn(Optional.of(qs));
        when(holidayService.isHoliday(any())).thenReturn(false);
        when(accessControlService.requireStudentProfile(studentUser)).thenReturn(studentProfile);

        assertThrows(BusinessRuleException.class, () -> qrSessionService.checkInStudent(studentUser, rawToken));
    }

    @Test
    void duplicateCheckInIsRejected() {
        String rawToken = TokenUtil.generateSecureToken();
        QrSession qs = openSession(rawToken, "cls-1", 0, 5);
        when(qrSessionRepository.findByTokenHash(TokenUtil.sha256Hex(rawToken))).thenReturn(Optional.of(qs));
        when(holidayService.isHoliday(any())).thenReturn(false);
        when(accessControlService.requireStudentProfile(studentUser)).thenReturn(studentProfile);
        when(attendanceRepository.findByStudentIdAndClassIdAndSubjectIdAndDateAndSessionNumber(any(), any(), any(), any(), anyInt()))
                .thenReturn(Optional.of(new Attendance()));

        assertThrows(DuplicateResourceException.class, () -> qrSessionService.checkInStudent(studentUser, rawToken));
    }

    private QrSession openSession(String rawToken, String classId, int lateAfterMin, int durationMin) {
        QrSession qs = new QrSession();
        qs.setId("qr-1");
        qs.setClassId(classId);
        qs.setSubjectId("sub-1");
        qs.setDate(LocalDate.now());
        qs.setSessionNumber(1);
        qs.setShortCode("ABC123");
        qs.setTokenHash(TokenUtil.sha256Hex(rawToken));
        qs.setCreatedAt(Instant.now());
        qs.setExpiresAt(Instant.now().plus(Duration.ofMinutes(durationMin)));
        qs.setLateAfterMinutes(lateAfterMin);
        qs.setActive(true);
        return qs;
    }
}
