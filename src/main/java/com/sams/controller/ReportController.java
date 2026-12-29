package com.sams.controller;

import com.sams.model.Student;
import com.sams.model.enums.Role;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.AccessControlService;
import com.sams.service.ActivityLogService;
import com.sams.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;
    private final AccessControlService accessControlService;
    private final ActivityLogService activityLogService;

    public ReportController(ReportService reportService,
                            AccessControlService accessControlService,
                            ActivityLogService activityLogService) {
        this.reportService = reportService;
        this.accessControlService = accessControlService;
        this.activityLogService = activityLogService;
    }

    @GetMapping
    public String reportsPage(Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        model.addAttribute("classes", accessControlService.getAccessibleClasses(user));
        model.addAttribute("subjects", accessControlService.getAccessibleSubjects(user, null));
        if (user.getRole() == Role.STUDENT) {
            model.addAttribute("studentProfile", accessControlService.requireStudentProfile(user));
        }
        model.addAttribute("pageTitle", "Reports & Exports");
        return "reports/index";
    }

    @GetMapping("/pdf/class")
    public ResponseEntity<byte[]> downloadClassPdf(@RequestParam String classId,
                                                   @RequestParam(required = false) String subjectId,
                                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        if (user.getRole() == Role.STUDENT) {
            throw new org.springframework.security.access.AccessDeniedException("Students can only download their own report.");
        }
        accessControlService.assertCanAccessClass(user, classId);

        byte[] pdf = reportService.generateClassSummaryPdf(classId, subjectId, startDate, endDate);
        activityLogService.log("REPORT_EXPORTED_PDF", "CLASS", classId, "Exported class summary PDF report");
        return buildFileResponse(pdf, "attendance-summary-" + classId + ".pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/pdf/student")
    public ResponseEntity<byte[]> downloadStudentPdf(@RequestParam(required = false) String studentId) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        String targetStudentId = resolveStudentId(user, studentId);
        accessControlService.assertCanAccessStudent(user, targetStudentId);

        byte[] pdf = reportService.generateStudentPdf(targetStudentId);
        activityLogService.log("REPORT_EXPORTED_PDF", "STUDENT", targetStudentId, "Exported student attendance PDF report");
        return buildFileResponse(pdf, "student-attendance-" + targetStudentId + ".pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/excel/class")
    public ResponseEntity<byte[]> downloadClassExcel(@RequestParam String classId,
                                                     @RequestParam(required = false) String subjectId,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        if (user.getRole() == Role.STUDENT) {
            throw new org.springframework.security.access.AccessDeniedException("Students can only download their own report.");
        }
        accessControlService.assertCanAccessClass(user, classId);

        byte[] xlsx = reportService.generateClassSummaryExcel(classId, subjectId, startDate, endDate);
        activityLogService.log("REPORT_EXPORTED_EXCEL", "CLASS", classId, "Exported class summary Excel report");
        return buildFileResponse(xlsx, "attendance-summary-" + classId + ".xlsx",
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    @GetMapping("/excel/records")
    public ResponseEntity<byte[]> downloadDetailedExcel(@RequestParam String classId,
                                                        @RequestParam(required = false) String subjectId,
                                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        if (user.getRole() == Role.STUDENT) {
            throw new org.springframework.security.access.AccessDeniedException("Students can only download their own report.");
        }
        accessControlService.assertCanAccessClass(user, classId);

        byte[] xlsx = reportService.generateDetailedRecordsExcel(classId, subjectId, startDate, endDate);
        activityLogService.log("REPORT_EXPORTED_EXCEL", "CLASS", classId, "Exported detailed attendance Excel report");
        return buildFileResponse(xlsx, "attendance-detailed-" + classId + ".xlsx",
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    @GetMapping("/excel/student")
    public ResponseEntity<byte[]> downloadStudentExcel(@RequestParam(required = false) String studentId) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        String targetStudentId = resolveStudentId(user, studentId);
        accessControlService.assertCanAccessStudent(user, targetStudentId);

        byte[] xlsx = reportService.generateStudentExcel(targetStudentId);
        activityLogService.log("REPORT_EXPORTED_EXCEL", "STUDENT", targetStudentId, "Exported student attendance Excel report");
        return buildFileResponse(xlsx, "student-attendance-" + targetStudentId + ".xlsx",
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    private String resolveStudentId(CustomUserDetails user, String requestedId) {
        if (user.getRole() == Role.STUDENT) {
            Student me = accessControlService.requireStudentProfile(user);
            return me.getId();
        }
        if (requestedId == null || requestedId.isBlank()) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        return requestedId;
    }

    private ResponseEntity<byte[]> buildFileResponse(byte[] bytes, String filename, MediaType mediaType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
