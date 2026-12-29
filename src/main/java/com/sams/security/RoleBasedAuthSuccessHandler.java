package com.sams.security;

import com.sams.model.ActivityLog;
import com.sams.repository.ActivityLogRepository;
import com.sams.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;

@Component
public class RoleBasedAuthSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;

    public RoleBasedAuthSuccessHandler(UserRepository userRepository, ActivityLogRepository activityLogRepository) {
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        setDefaultTargetUrl("/dashboard");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        if (authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            userRepository.findById(userDetails.getId()).ifPresent(user -> {
                user.setLastLoginAt(Instant.now());
                userRepository.save(user);
            });
            ActivityLog log = new ActivityLog(
                    userDetails.getId(),
                    userDetails.getUsername(),
                    userDetails.getRole().name(),
                    "LOGIN",
                    "USER",
                    userDetails.getId(),
                    "User signed in successfully",
                    Instant.now()
            );
            log.setIpAddress(request.getRemoteAddr());
            activityLogRepository.save(log);
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
