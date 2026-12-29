package com.sams.config;

import com.sams.security.RoleBasedAuthSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final RoleBasedAuthSuccessHandler successHandler;

    public SecurityConfig(RoleBasedAuthSuccessHandler successHandler) {
        this.successHandler = successHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers("/", "/login", "/setup", "/error").permitAll()
                        .requestMatchers("/admin/**", "/api/analytics/admin/**").hasRole("ADMIN")
                        .requestMatchers("/teacher/**", "/api/analytics/teacher/**").hasRole("TEACHER")
                        .requestMatchers("/student/**", "/api/analytics/student/**").hasRole("STUDENT")
                        .requestMatchers("/qr/scan", "/qr/check-in").hasRole("STUDENT")
                        .requestMatchers("/qr/sessions/**", "/api/qr/**").hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers("/attendance/mark", "/attendance/low", "/attendance/*/edit", "/attendance/*/history")
                                .hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers("/attendance/my").hasRole("STUDENT")
                        .requestMatchers("/attendance/records", "/attendance/calendar").authenticated()
                        .requestMatchers("/reports/**").hasAnyRole("ADMIN", "TEACHER", "STUDENT")
                        .requestMatchers("/holidays/new", "/holidays/*/edit", "/holidays/*/delete").hasRole("ADMIN")
                        .requestMatchers("/timetables/new", "/timetables/*/edit", "/timetables/*/delete").hasRole("ADMIN")
                        .requestMatchers("/leaves/new").hasRole("STUDENT")
                        .requestMatchers("/leaves/*/review").hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers("/leaves/*/cancel").hasRole("STUDENT")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler(successHandler)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutRequestMatcher(new AntPathRequestMatcher("/logout", "POST"))
                        .logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/access-denied")
                )
                .sessionManagement(session -> session
                        .maximumSessions(3)
                );

        return http.build();
    }
}
