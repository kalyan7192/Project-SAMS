package com.sams.security;

import com.sams.config.AppProperties;
import com.sams.config.SecurityConfig;
import com.sams.controller.AuthController;
import com.sams.model.enums.Role;
import com.sams.repository.ActivityLogRepository;
import com.sams.repository.UserRepository;
import com.sams.service.ActivityLogService;
import com.sams.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, RoleBasedAuthSuccessHandler.class})
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private UserRepository userRepository;
    @MockitoBean private ActivityLogRepository activityLogRepository;
    @MockitoBean private ActivityLogService activityLogService;
    @MockitoBean private NotificationService notificationService;

    @Test
    void loginPageIsPublic() throws Exception {
        when(userRepository.countByRole(Role.ADMIN)).thenReturn(1L);
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"));
    }

    @Test
    void rootRedirectsToSetupWhenNoAdminExists() throws Exception {
        when(userRepository.countByRole(Role.ADMIN)).thenReturn(0L);
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/setup"));
    }

    @Test
    void unauthenticatedUserIsRedirectedToLoginForProtectedRoutes() throws Exception {
        mockMvc.perform(get("/admin/students"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotAccessAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/students"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void teacherCannotAccessAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/teachers"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void teacherCannotAccessStudentQrScanRoute() throws Exception {
        mockMvc.perform(get("/qr/scan"))
                .andExpect(status().isForbidden());
    }
}
