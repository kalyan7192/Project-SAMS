package com.sams.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sams")
public class AppProperties {

    private String appName = "Student Attendance Management System";
    private String institutionName = "College Department Portal";
    private String baseUrl = "http://localhost:8080";
    private AttendanceProps attendance = new AttendanceProps();
    private QrProps qr = new QrProps();
    private BootstrapProps bootstrap = new BootstrapProps();

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }

    public String getInstitutionName() {
        return institutionName;
    }

    public void setInstitutionName(String institutionName) {
        this.institutionName = institutionName;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public AttendanceProps getAttendance() {
        return attendance;
    }

    public void setAttendance(AttendanceProps attendance) {
        this.attendance = attendance;
    }

    public QrProps getQr() {
        return qr;
    }

    public void setQr(QrProps qr) {
        this.qr = qr;
    }

    public BootstrapProps getBootstrap() {
        return bootstrap;
    }

    public void setBootstrap(BootstrapProps bootstrap) {
        this.bootstrap = bootstrap;
    }

    public static class AttendanceProps {
        private double lowThreshold = 75.0;
        private int defaultPageSize = 15;
        private String timezone = "Asia/Kolkata";

        public double getLowThreshold() {
            return lowThreshold;
        }

        public void setLowThreshold(double lowThreshold) {
            this.lowThreshold = lowThreshold;
        }

        public int getDefaultPageSize() {
            return defaultPageSize;
        }

        public void setDefaultPageSize(int defaultPageSize) {
            this.defaultPageSize = defaultPageSize;
        }

        public String getTimezone() {
            return timezone;
        }

        public void setTimezone(String timezone) {
            this.timezone = timezone;
        }
    }

    public static class QrProps {
        private int defaultDurationMinutes = 5;
        private int maxDurationMinutes = 30;

        public int getDefaultDurationMinutes() {
            return defaultDurationMinutes;
        }

        public void setDefaultDurationMinutes(int defaultDurationMinutes) {
            this.defaultDurationMinutes = defaultDurationMinutes;
        }

        public int getMaxDurationMinutes() {
            return maxDurationMinutes;
        }

        public void setMaxDurationMinutes(int maxDurationMinutes) {
            this.maxDurationMinutes = maxDurationMinutes;
        }
    }

    public static class BootstrapProps {
        private AdminProps admin = new AdminProps();

        public AdminProps getAdmin() {
            return admin;
        }

        public void setAdmin(AdminProps admin) {
            this.admin = admin;
        }
    }

    public static class AdminProps {
        private String username = "";
        private String password = "";
        private String email = "";
        private String fullName = "System Administrator";

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }
    }
}
