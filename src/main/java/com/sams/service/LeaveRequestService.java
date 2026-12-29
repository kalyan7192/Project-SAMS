package com.sams.service;

import com.sams.dto.LeaveRequestForm;
import com.sams.dto.LeaveReviewForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.LeaveRequest;
import com.sams.model.Student;
import com.sams.model.Teacher;
import com.sams.model.enums.LeaveStatus;
import com.sams.model.enums.NotificationType;
import com.sams.model.enums.Role;
import com.sams.repository.LeaveRequestRepository;
import com.sams.repository.StudentRepository;
import com.sams.repository.TeacherRepository;
import com.sams.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final AccessControlService accessControlService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public LeaveRequestService(LeaveRequestRepository leaveRequestRepository,
                               StudentRepository studentRepository,
                               TeacherRepository teacherRepository,
                               AccessControlService accessControlService,
                               NotificationService notificationService,
                               ActivityLogService activityLogService) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.accessControlService = accessControlService;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    public LeaveRequest getById(String id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));
    }

    public Page<LeaveRequest> getForUser(CustomUserDetails user, LeaveStatus statusFilter, Pageable pageable) {
        if (user.getRole() == Role.ADMIN) {
            if (statusFilter != null) {
                return leaveRequestRepository.findByStatusOrderByCreatedAtDesc(statusFilter, pageable);
            }
            return leaveRequestRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = accessControlService.requireTeacherProfile(user);
            Set<String> classIds = accessControlService.getAssignedClassIdsForTeacher(teacher);
            if (classIds.isEmpty()) {
                return Page.empty(pageable);
            }
            if (statusFilter != null) {
                return leaveRequestRepository.findByClassIdInAndStatusOrderByCreatedAtDesc(classIds, statusFilter, pageable);
            }
            return leaveRequestRepository.findByClassIdInOrderByCreatedAtDesc(classIds, pageable);
        }
        Student student = accessControlService.requireStudentProfile(user);
        return leaveRequestRepository.findByStudentIdOrderByCreatedAtDesc(student.getId(), pageable);
    }

    public LeaveRequest submit(CustomUserDetails user, LeaveRequestForm form) {
        if (form.getEndDate().isBefore(form.getStartDate())) {
            throw new BusinessRuleException("Leave end date cannot be before start date.");
        }
        Student student = accessControlService.requireStudentProfile(user);

        LeaveRequest lr = new LeaveRequest();
        lr.setStudentId(student.getId());
        lr.setClassId(student.getClassId());
        lr.setSubjectId((form.getSubjectId() == null || form.getSubjectId().isBlank())
                ? null : form.getSubjectId().trim());
        lr.setStartDate(form.getStartDate());
        lr.setEndDate(form.getEndDate());
        lr.setReason(form.getReason().trim());
        lr.setStatus(LeaveStatus.PENDING);

        LeaveRequest saved = leaveRequestRepository.save(lr);

        activityLogService.log("LEAVE_SUBMITTED", "LEAVE_REQUEST", saved.getId(),
                student.getRollNumber() + " requested leave from " + saved.getStartDate() + " to " + saved.getEndDate());

        // Notify assigned teachers and admins
        String msg = String.format("%s (%s) submitted a leave request from %s to %s.",
                student.getFullName(), student.getRollNumber(), saved.getStartDate(), saved.getEndDate());
        List<Teacher> teachers = teacherRepository.findByAssignedClassIdsContaining(student.getClassId());
        for (Teacher t : teachers) {
            notificationService.create(t.getUserId(), "New Leave Request", msg,
                    NotificationType.LEAVE_REQUEST, "LEAVE_REQUEST", saved.getId(), "/leaves");
        }
        notificationService.notifyAdmins("New Leave Request", msg,
                NotificationType.LEAVE_REQUEST, "LEAVE_REQUEST", saved.getId(), "/leaves");

        return saved;
    }

    public LeaveRequest review(String id, CustomUserDetails reviewer, LeaveReviewForm form) {
        if (form.getDecision() != LeaveStatus.APPROVED && form.getDecision() != LeaveStatus.REJECTED) {
            throw new BusinessRuleException("Review decision must be APPROVED or REJECTED.");
        }
        LeaveRequest lr = getById(id);
        accessControlService.assertCanAccessClass(reviewer, lr.getClassId());

        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING leave requests can be reviewed.");
        }

        lr.setStatus(form.getDecision());
        lr.setReviewedByUserId(reviewer.getId());
        lr.setReviewedByUsername(reviewer.getUsername());
        lr.setReviewedAt(Instant.now());
        lr.setReviewRemarks(form.getReviewRemarks() != null ? form.getReviewRemarks().trim() : null);

        LeaveRequest saved = leaveRequestRepository.save(lr);
        activityLogService.log("LEAVE_" + form.getDecision().name(), "LEAVE_REQUEST", saved.getId(),
                reviewer.getUsername() + " " + form.getDecision().name().toLowerCase() + " leave request " + saved.getId());

        studentRepository.findById(lr.getStudentId()).ifPresent(student -> {
            String title = "Leave Request " + form.getDecision().getDisplayName();
            String message = String.format("Your leave request (%s to %s) was %s by %s.%s",
                    saved.getStartDate(), saved.getEndDate(),
                    form.getDecision().getDisplayName().toLowerCase(),
                    reviewer.getFullName(),
                    saved.getReviewRemarks() != null && !saved.getReviewRemarks().isBlank()
                            ? " Remarks: " + saved.getReviewRemarks() : "");
            notificationService.create(student.getUserId(), title, message,
                    NotificationType.LEAVE_DECISION, "LEAVE_REQUEST", saved.getId(), "/leaves");
        });

        return saved;
    }

    public LeaveRequest cancel(String id, CustomUserDetails user) {
        LeaveRequest lr = getById(id);
        Student student = accessControlService.requireStudentProfile(user);
        if (!lr.getStudentId().equals(student.getId())) {
            throw new AccessDeniedException("You can only cancel your own leave requests.");
        }
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING leave requests can be cancelled.");
        }
        lr.setStatus(LeaveStatus.CANCELLED);
        LeaveRequest saved = leaveRequestRepository.save(lr);
        activityLogService.log("LEAVE_CANCELLED", "LEAVE_REQUEST", saved.getId(),
                student.getRollNumber() + " cancelled leave request " + saved.getId());
        return saved;
    }
}
