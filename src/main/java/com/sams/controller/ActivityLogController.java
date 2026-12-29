package com.sams.controller;

import com.sams.service.ActivityLogService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/admin/activity-logs")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "") String entityType,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "20") int size,
                       Model model) {
        model.addAttribute("logsPage", activityLogService.searchLogs(q, entityType, PageRequest.of(page, size)));
        model.addAttribute("q", q);
        model.addAttribute("selectedEntityType", entityType);
        model.addAttribute("entityTypes", List.of(
                "USER", "STUDENT", "TEACHER", "CLASS", "SUBJECT",
                "ATTENDANCE", "TIMETABLE", "LEAVE_REQUEST", "HOLIDAY", "QR_SESSION", "SYSTEM"));
        model.addAttribute("pageTitle", "System Activity Logs");
        return "admin/activity-logs";
    }
}
