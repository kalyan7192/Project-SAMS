package com.sams.controller;

import com.sams.config.AppProperties;
import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {

    private final NotificationService notificationService;
    private final AppProperties appProperties;

    public GlobalModelAttributes(NotificationService notificationService, AppProperties appProperties) {
        this.notificationService = notificationService;
        this.appProperties = appProperties;
    }

    @ModelAttribute
    public void addGlobalAttributes(Model model, HttpServletRequest request) {
        model.addAttribute("appName", appProperties.getAppName());
        model.addAttribute("institutionName", appProperties.getInstitutionName());
        model.addAttribute("currentPath", request.getRequestURI());
        model.addAttribute("lowThreshold", appProperties.getAttendance().getLowThreshold());
        model.addAttribute("appTimezone", appProperties.getAttendance().getTimezone());

        CustomUserDetails user = SecurityUtils.getCurrentUser().orElse(null);
        if (user != null) {
            model.addAttribute("currentUser", user);
            model.addAttribute("currentRole", user.getRole().name());
            model.addAttribute("unreadNotificationCount", notificationService.getUnreadCount(user.getId()));
        } else {
            model.addAttribute("unreadNotificationCount", 0L);
        }
    }
}
