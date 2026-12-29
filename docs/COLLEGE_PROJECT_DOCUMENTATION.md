# Student Attendance Management System (SAMS) — College Project Documentation

## 1. Abstract
The **Student Attendance Management System (SAMS)** is a full-stack web application developed using **Java 21**, **Spring Boot 3.4**, **Spring Data MongoDB**, **MongoDB Atlas**, **Spring Security**, and **Thymeleaf**. It replaces error-prone paper registers and disconnected spreadsheets with a centralized, cloud-persisted, role-based academic attendance platform featuring real-time analytics, time-limited QR code check-in (ZXing), leave request workflows, holiday exclusions, audit trails, low-attendance alerts, and automated PDF (OpenPDF) and Excel (Apache POI) reports.

---

## 2. Problem Statement & Objectives
Manual attendance tracking creates problems including:
- Duplicate or inaccurate entries and proxy attendance
- Slow manual percentage calculations across holidays and approved leaves
- Lack of audit history when records are modified
- Delayed identification of students falling below the minimum 75% attendance requirement
- Effort-intensive report compilation for departments and faculty

**Objectives:**
1. Persist 100% of academic and attendance records in MongoDB Atlas with strong uniqueness constraints.
2. Enforce strict role-based security for **Admin**, **Teacher**, and **Student** accounts.
3. Provide deterministic attendance calculations excluding holidays and approved leaves.
4. Enable secure, time-limited QR code attendance to minimize proxy marking.
5. Generate downloadable PDF and Excel reports and database-derived analytics charts.
6. Maintain a complete audit trail for accountability.

---

## 3. Technology Stack
| Layer | Technology |
|---|---|
| Language | Java 21 |
| Backend Framework | Spring Boot 3.4.5 (Spring MVC, Validation) |
| Build Tool | Apache Maven 3.9+ |
| Database | MongoDB Atlas (Spring Data MongoDB) |
| Security | Spring Security 6 + BCrypt (strength 12) + CSRF |
| Frontend | Thymeleaf, HTML5, CSS3, Bootstrap 5.3, Bootstrap Icons |
| Charts & Scanner | Chart.js 4.4, `html5-qrcode` (browser camera) |
| QR Generation | Google ZXing 3.5.3 (`core` + `javase`) |
| PDF Reports | OpenPDF 2.0.3 |
| Excel Export | Apache POI OOXML 5.4.0 |
| Testing | JUnit 5, Mockito 5.18, Spring Security Test, MockMvc |

---

## 4. System Architecture

```mermaid
flowchart TD
    Browser["Web Browser (Admin / Teacher / Student)"]
    Sec["Spring Security Filter Chain (BCrypt + RBAC + CSRF)"]
    Ctrl["Spring MVC & REST Controllers"]
    Svc["Service Layer (Business Rules & Calculations)"]
    Calc["AttendanceCalculationService / ReportService / QrSessionService"]
    Repo["Spring Data MongoDB Repositories (12)"]
    Atlas[("MongoDB Atlas (sams_db)")]

    Browser --> Sec
    Sec --> Ctrl
    Ctrl --> Svc
    Svc --> Calc
    Svc --> Repo
    Repo --> Atlas
```

---

## 5. MongoDB Collections Schema Overview

```mermaid
erDiagram
    USERS ||--o| STUDENTS : links
    USERS ||--o| TEACHERS : links
    CLASSES ||--o{ STUDENTS : enrolls
    CLASSES }o--o{ SUBJECTS : includes
    TEACHERS }o--o{ CLASSES : assigned
    TEACHERS }o--o{ SUBJECTS : teaches
    STUDENTS ||--o{ ATTENDANCE : records
    CLASSES ||--o{ ATTENDANCE : groups
    SUBJECTS ||--o{ ATTENDANCE : tracks
    CLASSES ||--o{ TIMETABLES : schedules
    STUDENTS ||--o{ LEAVE_REQUESTS : submits
    CLASSES ||--o{ QR_SESSIONS : runs
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ ACTIVITY_LOGS : generates
```

All 12 collections: `users`, `students`, `teachers`, `classes`, `subjects`, `attendance`, `timetables`, `leave_requests`, `holidays`, `qr_sessions`, `activity_logs`, `notifications`.

---

## 6. Attendance Calculation Rules

The formula implemented in `AttendanceCalculationService.java` is:

$$\text{Attendance \%} = \frac{\text{PRESENT} + \text{LATE}}{\text{Conducted Sessions}} \times 100$$

1. **Present & Late**: Both `PRESENT` and `LATE` count toward attended sessions.
2. **Holidays**: Any date stored in `holidays` is excluded from `conductedSessions` for all students. Attendance marking and QR creation on holiday dates are blocked by server validation.
3. **Approved Leave**: Any session falling inside an `APPROVED` leave request for a student (either full-day or matching `subjectId`) is excluded from that student's `conductedSessions` denominator and displayed under `Approved Leave Excluded`. `PENDING`, `REJECTED`, or `CANCELLED` leaves are **not** excluded.
4. **Zero Conducted Sessions**: Returns `0.0%` with `hasConductedSessions = false` (rendered as `N/A`), preventing division-by-zero errors.
5. **Low Attendance Threshold**: Configurable via `sams.attendance.low-threshold` (default `75.0%`).

---

## 7. Security & QR Check-In Workflow

- **Authentication**: Spring Security form login accepting username or email; passwords hashed using `BCryptPasswordEncoder(12)`.
- **No Hardcoded Credentials**: MongoDB credentials come exclusively from `MONGODB_URI` environment variable. Initial admin creation uses either env vars (`SAMS_ADMIN_USERNAME`/`SAMS_ADMIN_PASSWORD`) or the one-time `/setup` browser wizard (automatically locked after the first admin is stored).
- **CSRF Protection**: Enabled on all state-changing `POST` endpoints.
- **Role-Based Access**: Enforced centrally in `SecurityConfig` and `AccessControlService` (prevents horizontal privilege escalation between students or unassigned teacher classes).
- **QR Attendance Flow**:
  1. Teacher/Admin creates a QR session with configurable expiry (1–30 min) and optional late window.
  2. Server generates a 32-byte `SecureRandom` token, stores only its **SHA-256 hash** in `qr_sessions`, and renders a ZXing PNG QR code.
  3. Student scans the QR code (or enters the short session code).
  4. Server validates: token exists, session active, not expired, not a holiday, student belongs to session's class, and no duplicate attendance record exists (reinforced by unique compound MongoDB index `uk_attendance_session`).
  5. Records attendance with `source = QR`, logs activity, increments scan count, and triggers low-attendance alert check.

---

## 8. Key Modules & Layering
- `com.sams.config`: Security, Mongo auditing, deterministic index creation, optional admin bootstrap, optional `@Profile("seed")` runner.
- `com.sams.model`: 12 MongoDB document entities, enums, embedded `AttendanceHistoryEntry`.
- `com.sams.repository`: 12 Spring Data MongoDB repositories.
- `com.sams.dto`: Validated form objects and analytics/report DTOs.
- `com.sams.service`: Clean business logic layer separated from MVC controllers.
- `com.sams.controller`: Role-scoped Spring MVC & REST controllers + `GlobalModelAttributes`.
- `com.sams.exception`: Custom domain exceptions + `GlobalExceptionHandler`.
- `com.sams.util`: `TokenUtil` (SecureRandom + SHA-256), `QrCodeGenerator` (ZXing), `DateTimeUtil`.

---

## 9. Testing Summary
Automated JUnit 5 + Mockito + MockMvc tests (`mvn test`) validate:
- `AttendanceCalculationServiceTest` (5 tests) — formula, holiday/leave exclusions, zero-division, aggregates
- `QrSessionServiceTest` (6 tests) — hashing, PNG magic bytes, late marking, expiry, class mismatch, duplicate prevention
- `LeaveRequestServiceTest` (3 tests) — date validation, pending submission, approval & notification
- `TimetableServiceTest` (3 tests) — time range, class overlap, teacher conflict
- `AttendanceServiceAuditTest` (2 tests) — holiday block, audit history & activity log creation
- `PasswordEncodingTest` (1 test) — BCrypt hash verification
- `ReportServiceTest` (1 test) — OpenPDF `%PDF` & Apache POI `.xlsx` (`PK`) output validation
- `SecurityAuthorizationTest` (6 tests) — public login/setup routing, redirect unauthenticated users, 403 enforcement across roles

---

## 10. Future Enhancements
- Email / SMS gateway integration for low-attendance alerts to guardians
- Geofencing / campus IP subnet checks for QR check-ins
- Multi-campus / multi-department tenant isolation
- Scheduled nightly attendance digest jobs
- Progressive Web App (PWA) support for mobile student check-in

---

## 11. Sample Viva Questions & Answers
1. **Why MongoDB Atlas instead of a relational DB?**
   Flexible embedded audit histories (`attendance.history`) fit document modeling naturally, cloud hosting requires no local DB installation, and compound unique indexes still enforce strict session uniqueness.
2. **How do you prevent duplicate attendance for the same student and lecture?**
   Both application-level lookup and a MongoDB unique compound index `uk_attendance_session` on `(studentId, classId, subjectId, date, sessionNumber)`.
3. **Why store a SHA-256 hash of the QR token instead of the raw token?**
   To prevent database read exposure from allowing forged check-ins while still allowing fast O(log n) indexed lookup via `uk_qr_token_hash`.
4. **How are approved leaves handled in percentage calculations?**
   They are excluded from the student's `conductedSessions` denominator rather than counted as absent or blindly present, ensuring fair and transparent reporting.
5. **How does the app prevent a student from viewing another student's data?**
   `AccessControlService.assertCanAccessStudent` checks that `STUDENT` role users match `student.userId == currentUser.id`, and `/attendance/my` and `/reports/*/student` resolve strictly from the authenticated session.
