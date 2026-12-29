package com.sams.controller;

import com.sams.dto.SetupAdminForm;
import com.sams.model.User;
import com.sams.model.enums.Role;
import com.sams.repository.UserRepository;
import com.sams.security.SecurityUtils;
import com.sams.service.ActivityLogService;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/")
    public String home() {
        if (SecurityUtils.getCurrentUser().isPresent()) {
            return "redirect:/dashboard";
        }
        if (userRepository.countByRole(Role.ADMIN) == 0) {
            return "redirect:/setup";
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        if (SecurityUtils.getCurrentUser().isPresent()) {
            return "redirect:/dashboard";
        }
        model.addAttribute("needsSetup", userRepository.countByRole(Role.ADMIN) == 0);
        return "auth/login";
    }

    @GetMapping("/setup")
    public String setupPage(Model model) {
        if (userRepository.countByRole(Role.ADMIN) > 0) {
            return "redirect:/login";
        }
        model.addAttribute("setupForm", new SetupAdminForm());
        return "auth/setup";
    }

    @PostMapping("/setup")
    public String completeSetup(@Valid @ModelAttribute("setupForm") SetupAdminForm form,
                                BindingResult result,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (userRepository.countByRole(Role.ADMIN) > 0) {
            redirectAttributes.addFlashAttribute("infoMessage", "Administrator account is already configured.");
            return "redirect:/login";
        }
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Passwords do not match");
        }
        String username = form.getUsername() != null ? form.getUsername().trim().toLowerCase() : "";
        String email = form.getEmail() != null ? form.getEmail().trim().toLowerCase() : "";
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            result.rejectValue("username", "duplicate", "Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            result.rejectValue("email", "duplicate", "Email already registered");
        }
        if (result.hasErrors()) {
            return "auth/setup";
        }

        User admin = new User();
        admin.setFullName(form.getFullName().trim());
        admin.setUsername(username);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        User saved = userRepository.save(admin);

        activityLogService.logAs(saved.getId(), saved.getUsername(), Role.ADMIN.name(),
                "INITIAL_ADMIN_CREATED", "USER", saved.getId(),
                "Initial administrator account created via first-run setup wizard");

        redirectAttributes.addFlashAttribute("successMessage",
                "Administrator account created successfully! Please sign in.");
        return "redirect:/login";
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Denied");
        model.addAttribute("errorMessage", "You do not have permission to view this page.");
        return "error/error";
    }
}
