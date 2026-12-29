package com.sams.service;

import com.sams.dto.LeaveRequestForm;
import com.sams.dto.LeaveReviewForm;
import com.sams.exception.BusinessRuleException;
import com.sams.model.LeaveRequest;
import com.sams.model.Student;
import com.sams.model.User;
import com.sams.model.enums.LeaveStatus;
import com.sams.model.enums.Role;
import com.sams.repository.LeaveRequestRepository;
import com.sams.repository.StudentRepository;
import com.sams.repository.TeacherRepository;
import com.sams.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveRequestServiceTest {

    @Mock private LeaveRequestRepository leaveRequestRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private TeacherRepository teacherRepository;
    @Mock private AccessControlService accessControlService;
    @Mock private NotificationService notificationService;
    @Mock private ActivityLogService activityLogService;

    private LeaveRequestService service;
    private CustomUserDetails studentUser;
    private CustomUserDetails teacherUser;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new LeaveRequestService(leaveRequestRepository, studentRepository,
                teacherRepository, accessControlService, notificationService, activityLogService);

        User su = new User();
        su.setId("u-s1"); su.setUsername("stu1"); su.setFullName("Aarav");
        su.setRole(Role.STUDENT); su.setPasswordHash("x"); su.setEnabled(true);
        studentUser = new CustomUserDetails(su);

        User tu = new User();
        tu.setId("u-t1"); tu.setUsername("prof1"); tu.setFullName("Prof Sharma");
        tu.setRole(Role.TEACHER); tu.setPasswordHash("x"); tu.setEnabled(true);
        teacherUser = new CustomUserDetails(tu);

        student = new Student();
        student.setId("s1"); student.setUserId("u-s1"); student.setClassId("c1"); student.setRollNumber("CS001");
    }

    @Test
    void rejectsEndDateBeforeStartDate() {
        LeaveRequestForm form = new LeaveRequestForm();
        form.setStartDate(LocalDate.of(2026, 4, 10));
        form.setEndDate(LocalDate.of(2026, 4, 8));
        form.setReason("Family function");

        assertThrows(BusinessRuleException.class, () -> service.submit(studentUser, form));
    }

    @Test
    void submitsValidLeaveAsPending() {
        when(accessControlService.requireStudentProfile(studentUser)).thenReturn(student);
        when(teacherRepository.findByAssignedClassIdsContaining("c1")).thenReturn(List.of());
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(inv -> {
            LeaveRequest lr = inv.getArgument(0);
            lr.setId("lr-1");
            return lr;
        });

        LeaveRequestForm form = new LeaveRequestForm();
        form.setStartDate(LocalDate.of(2026, 4, 10));
        form.setEndDate(LocalDate.of(2026, 4, 12));
        form.setReason("Medical rest advised");

        LeaveRequest saved = service.submit(studentUser, form);
        assertEquals(LeaveStatus.PENDING, saved.getStatus());
        assertEquals("s1", saved.getStudentId());
        verify(notificationService).notifyAdmins(any(), any(), any(), any(), eq("lr-1"), any());
    }

    @Test
    void approvesPendingLeaveAndNotifiesStudent() {
        LeaveRequest lr = new LeaveRequest();
        lr.setId("lr-1"); lr.setStudentId("s1"); lr.setClassId("c1");
        lr.setStartDate(LocalDate.of(2026, 4, 10)); lr.setEndDate(LocalDate.of(2026, 4, 11));
        lr.setStatus(LeaveStatus.PENDING);

        when(leaveRequestRepository.findById("lr-1")).thenReturn(Optional.of(lr));
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studentRepository.findById("s1")).thenReturn(Optional.of(student));

        LeaveReviewForm review = new LeaveReviewForm();
        review.setDecision(LeaveStatus.APPROVED);
        review.setReviewRemarks("Verified");

        LeaveRequest updated = service.review("lr-1", teacherUser, review);
        assertEquals(LeaveStatus.APPROVED, updated.getStatus());
        assertEquals("prof1", updated.getReviewedByUsername());
        verify(notificationService).create(eq("u-s1"), any(), any(), any(), eq("LEAVE_REQUEST"), eq("lr-1"), any());
    }
}
