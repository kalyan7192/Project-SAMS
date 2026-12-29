package com.sams.security;

import com.sams.model.enums.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<CustomUserDetails> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails details) {
            return Optional.of(details);
        }
        return Optional.empty();
    }

    public static String getCurrentUserId() {
        return getCurrentUser().map(CustomUserDetails::getId).orElse(null);
    }

    public static String getCurrentUsername() {
        return getCurrentUser().map(CustomUserDetails::getUsername).orElse("system");
    }

    public static Role getCurrentRole() {
        return getCurrentUser().map(CustomUserDetails::getRole).orElse(null);
    }

    public static boolean hasRole(Role role) {
        return getCurrentUser().map(u -> u.getRole() == role).orElse(false);
    }
}
