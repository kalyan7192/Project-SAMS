package com.sams.controller;

import com.sams.security.CustomUserDetails;
import com.sams.security.SecurityUtils;
import com.sams.service.NotificationService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "false") boolean unreadOnly,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "20") int size,
                       Model model) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        model.addAttribute("notificationsPage",
                notificationService.getForUser(user.getId(), unreadOnly, PageRequest.of(page, size)));
        model.addAttribute("unreadOnly", unreadOnly);
        model.addAttribute("pageTitle", "Notifications");
        return "notifications/list";
    }

    @PostMapping("/{id}/read")
    public String markRead(@PathVariable String id, RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        notificationService.markAsRead(id, user.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Notification marked as read.");
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllRead(RedirectAttributes redirectAttributes) {
        CustomUserDetails user = SecurityUtils.getCurrentUser().orElseThrow();
        int count = notificationService.markAllAsRead(user.getId());
        redirectAttributes.addFlashAttribute("successMessage", count + " notification(s) marked as read.");
        return "redirect:/notifications";
    }
}
