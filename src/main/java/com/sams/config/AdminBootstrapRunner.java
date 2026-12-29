package com.sams.config;

import com.sams.model.ActivityLog;
import com.sams.model.User;
import com.sams.model.enums.Role;
import com.sams.repository.ActivityLogRepository;
import com.sams.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Optionally creates the initial ADMIN user strictly from environment variables
 * (SAMS_ADMIN_USERNAME, SAMS_ADMIN_PASSWORD, SAMS_ADMIN_EMAIL).
 * If those env vars are not provided and no admin exists, the browser /setup wizard
 * allows creating the first admin securely without any hardcoded passwords.
 */
@Component
@Order(2)
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public AdminBootstrapRunner(UserRepository userRepository,
                                ActivityLogRepository activityLogRepository,
                                PasswordEncoder passwordEncoder,
                                AppProperties appProperties) {
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        long adminCount = userRepository.countByRole(Role.ADMIN);
        if (adminCount > 0) {
            return;
        }

        AppProperties.AdminProps cfg = appProperties.getBootstrap().getAdmin();
        if (cfg.getUsername() == null || cfg.getUsername().isBlank()
                || cfg.getPassword() == null || cfg.getPassword().isBlank()) {
            log.info("No ADMIN account exists yet. Open /setup in your browser to create the initial Administrator account, " +
                    "or set SAMS_ADMIN_USERNAME and SAMS_ADMIN_PASSWORD environment variables.");
            return;
        }

        String username = cfg.getUsername().trim().toLowerCase();
        String email = (cfg.getEmail() == null || cfg.getEmail().isBlank())
                ? username + "@sams.local"
                : cfg.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            log.warn("Bootstrap admin skipped because username '{}' already exists.", username);
            return;
        }

        User admin = new User();
        admin.setUsername(username);
        admin.setEmail(email);
        admin.setFullName(cfg.getFullName() == null || cfg.getFullName().isBlank()
                ? "System Administrator" : cfg.getFullName().trim());
        admin.setPasswordHash(passwordEncoder.encode(cfg.getPassword()));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        User saved = userRepository.save(admin);

        activityLogRepository.save(new ActivityLog(
                saved.getId(), saved.getUsername(), Role.ADMIN.name(),
                "ADMIN_BOOTSTRAP", "USER", saved.getId(),
                "Initial administrator account created from environment configuration",
                Instant.now()
        ));
        log.info("Initial ADMIN account '{}' created successfully in MongoDB.", saved.getUsername());
    }
}
