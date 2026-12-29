package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.dto.QrSessionCreateForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.*;
import com.sams.model.embedded.AttendanceHistoryEntry;
import com.sams.model.enums.AttendanceSource;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.Role;
import com.sams.repository.AttendanceRepository;
import com.sams.repository.QrSessionRepository;
import com.sams.repository.TeacherRepository;
import com.sams.security.CustomUserDetails;
import com.sams.util.TokenUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class QrSessionService {

    public record CreatedQrSession(QrSession session, String rawToken) {}

    private final QrSessionRepository qrSessionRepository;
    private final AttendanceRepository attendanceRepository;
    private final TeacherRepository teacherRepository;
    private final HolidayService holidayService;
    private final AccessControlService accessControlService;
    private final ActivityLogService activityLogService;
    private final LowAttendanceAlertService lowAttendanceAlertService;
    private final AppProperties appProperties;

    public QrSessionService(QrSessionRepository qrSessionRepository,
                            AttendanceRepository attendanceRepository,
                            TeacherRepository teacherRepository,
                            HolidayService holidayService,
                            AccessControlService accessControlService,
                            ActivityLogService activityLogService,
                            LowAttendanceAlertService lowAttendanceAlertService,
                            AppProperties appProperties) {
        this.qrSessionRepository = qrSessionRepository;
        this.attendanceRepository = attendanceRepository;
        this.teacherRepository = teacherRepository;
        this.holidayService = holidayService;
        this.accessControlService = accessControlService;
        this.activityLogService = activityLogService;
        this.lowAttendanceAlertService = lowAttendanceAlertService;
        this.appProperties = appProperties;
    }

    public CreatedQrSession createSession(CustomUserDetails user, QrSessionCreateForm form) {
        accessControlService.assertCanManageClassSubject(user, form.getClassId(), form.getSubjectId());

        if (holidayService.isHoliday(form.getDate())) {
            Holiday h = holidayService.getByDate(form.getDate());
            throw new BusinessRuleException("Cannot start a QR session on a holiday: "
                    + (h != null ? h.getName() : form.getDate().toString()));
        }

        int maxMinutes = appProperties.getQr().getMaxDurationMinutes();
        if (form.getDurationMinutes() < 1 || form.getDurationMinutes() > maxMinutes) {
            throw new BusinessRuleException("QR duration must be between 1 and " + maxMinutes + " minutes.");
        }
        if (form.getLateAfterMinutes() > form.getDurationMinutes()) {
            throw new BusinessRuleException("Late threshold cannot exceed session duration.");
        }

        String teacherId = null;
        if (user.getRole() == Role.TEACHER) {
            teacherId = teacherRepository.findByUserId(user.getId()).map(Teacher::getId).orElse(null);
        }

        String rawToken = TokenUtil.generateSecureToken();
        String tokenHash = TokenUtil.sha256Hex(rawToken);
        String shortCode = generateUniqueShortCode();
        Instant now = Instant.now();

        QrSession session = new QrSession();
        session.setClassId(form.getClassId());
        session.setSubjectId(form.getSubjectId());
        session.setTeacherId(teacherId);
        session.setCreatedByUserId(user.getId());
        session.setCreatedByUsername(user.getUsername());
        session.setDate(form.getDate());
        session.setSessionNumber(form.getSessionNumber());
        session.setTokenHash(tokenHash);
        session.setShortCode(shortCode);
        session.setCreatedAt(now);
        session.setDurationMinutes(form.getDurationMinutes());
        session.setLateAfterMinutes(form.getLateAfterMinutes());
        session.setExpiresAt(now.plus(Duration.ofMinutes(form.getDurationMinutes())));
        session.setActive(true);

        QrSession saved = qrSessionRepository.save(session);
        activityLogService.log("QR_SESSION_CREATED", "QR_SESSION", saved.getId(),
                String.format("Started QR attendance session (code %s) for %s, expires in %d min",
                        shortCode, saved.getDate(), saved.getDurationMinutes()));
        return new CreatedQrSession(saved, rawToken);
    }

    public QrSession getByIdAuthorized(CustomUserDetails user, String id) {
        QrSession session = qrSessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("QR session not found"));
        if (user.getRole() != Role.ADMIN) {
            accessControlService.assertCanAccessClass(user, session.getClassId());
        }
        return session;
    }

    public List<QrSession> listForUser(CustomUserDetails user) {
        if (user.getRole() == Role.ADMIN) {
            return qrSessionRepository.findAllByOrderByCreatedAtDesc();
        }
        Teacher teacher = accessControlService.requireTeacherProfile(user);
        Set<String> classIds = accessControlService.getAssignedClassIdsForTeacher(teacher);
        if (classIds.isEmpty()) {
            return List.of();
        }
        return qrSessionRepository.findByClassIdInOrderByCreatedAtDesc(classIds);
    }

    public QrSession closeSession(CustomUserDetails user, String id) {
        QrSession session = getByIdAuthorized(user, id);
        if (session.isActive()) {
            session.setActive(false);
            session.setClosedAt(Instant.now());
            session.setClosedByUsername(user.getUsername());
            qrSessionRepository.save(session);
            activityLogService.log("QR_SESSION_CLOSED", "QR_SESSION", session.getId(),
                    "Closed QR session " + session.getShortCode());
        }
        return session;
    }

    /**
     * Validates a QR token or short code and records student attendance securely.
     */
    public Attendance checkInStudent(CustomUserDetails user, String rawTokenOrCode) {
        if (user.getRole() != Role.STUDENT) {
            throw new BusinessRuleException("Only students can check in using a QR attendance code.");
        }
        if (rawTokenOrCode == null || rawTokenOrCode.isBlank()) {
            throw new BusinessRuleException("QR token or session code is required.");
        }

        String input = rawTokenOrCode.trim();
        // If student pasted the full check-in URL, extract the token query parameter
        if (input.contains("token=")) {
            int idx = input.indexOf("token=") + 6;
            int amp = input.indexOf('&', idx);
            input = amp > idx ? input.substring(idx, amp) : input.substring(idx);
        }

        final String cleanedInput = input;
        String hash = TokenUtil.sha256Hex(cleanedInput);
        QrSession session = qrSessionRepository.findByTokenHash(hash)
                .or(() -> qrSessionRepository.findByShortCodeIgnoreCaseAndActiveTrue(cleanedInput.toUpperCase()))
                .orElseThrow(() -> new BusinessRuleException("Invalid or unrecognized QR attendance code."));

        Instant now = Instant.now();
        if (!session.isActive()) {
            throw new BusinessRuleException("This QR attendance session has been closed by the instructor.");
        }
        if (session.isExpired(now)) {
            throw new BusinessRuleException("This QR attendance session has expired.");
        }
        if (holidayService.isHoliday(session.getDate())) {
            throw new BusinessRuleException("Attendance cannot be marked on a holiday.");
        }

        Student student = accessControlService.requireStudentProfile(user);
        if (!student.isActive()) {
            throw new BusinessRuleException("Your student profile is inactive.");
        }
        if (!session.getClassId().equals(student.getClassId())) {
            throw new BusinessRuleException("This QR session is for a different class and cannot be used by your account.");
        }

        boolean alreadyRecorded = attendanceRepository
                .findByStudentIdAndClassIdAndSubjectIdAndDateAndSessionNumber(
                        student.getId(), session.getClassId(), session.getSubjectId(),
                        session.getDate(), session.getSessionNumber())
                .isPresent();
        if (alreadyRecorded || session.getScannedStudentIds().contains(student.getId())) {
            throw new DuplicateResourceException("Your attendance has already been recorded for this session.");
        }

        AttendanceStatus status = AttendanceStatus.PRESENT;
        if (session.getLateAfterMinutes() > 0 && session.getCreatedAt() != null) {
            long elapsedMinutes = Duration.between(session.getCreatedAt(), now).toMinutes();
            if (elapsedMinutes >= session.getLateAfterMinutes()) {
                status = AttendanceStatus.LATE;
            }
        }

        Attendance attendance = new Attendance();
        attendance.setStudentId(student.getId());
        attendance.setClassId(session.getClassId());
        attendance.setSubjectId(session.getSubjectId());
        attendance.setTeacherId(session.getTeacherId());
        attendance.setDate(session.getDate());
        attendance.setSessionNumber(session.getSessionNumber());
        attendance.setStatus(status);
        attendance.setSource(AttendanceSource.QR);
        attendance.setQrSessionId(session.getId());
        attendance.setRemarks("Marked via QR code session " + session.getShortCode());
        attendance.setMarkedByUserId(user.getId());
        attendance.setMarkedByUsername(user.getUsername());
        attendance.setMarkedAt(now);
        attendance.addHistoryEntry(new AttendanceHistoryEntry(
                null, status, user.getId(), user.getUsername(), now,
                "Student QR check-in (" + session.getShortCode() + ")", AttendanceSource.QR
        ));

        Attendance saved;
        try {
            saved = attendanceRepository.save(attendance);
        } catch (DuplicateKeyException ex) {
            throw new DuplicateResourceException("Attendance already recorded for this session.");
        }

        if (!session.getScannedStudentIds().contains(student.getId())) {
            session.getScannedStudentIds().add(student.getId());
            session.setScanCount(session.getScannedStudentIds().size());
            qrSessionRepository.save(session);
        }

        activityLogService.log("QR_CHECK_IN", "ATTENDANCE", saved.getId(),
                String.format("Student %s checked in via QR (%s) as %s",
                        student.getRollNumber(), session.getShortCode(), status));
        lowAttendanceAlertService.checkAndNotifyStudentSubject(student.getId(), session.getSubjectId());
        return saved;
    }

    public String buildCheckInUrl(String rawToken) {
        String base = appProperties.getBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/qr/check-in?token=" + rawToken;
    }

    private String generateUniqueShortCode() {
        for (int i = 0; i < 10; i++) {
            String code = TokenUtil.generateShortCode(6);
            if (qrSessionRepository.findByShortCodeIgnoreCaseAndActiveTrue(code).isEmpty()) {
                return code;
            }
        }
        return TokenUtil.generateShortCode(8);
    }
}
