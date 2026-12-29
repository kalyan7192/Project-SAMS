# Student Attendance Management System (SAMS)

A complete, college-level full-stack **Student Attendance Management System** built with **Java 21**, **Spring Boot 3.4**, **Maven**, **Spring Data MongoDB (MongoDB Atlas)**, **Spring Security (BCrypt)**, **Thymeleaf**, **Bootstrap 5.3**, **Chart.js**, **ZXing QR Codes**, **OpenPDF**, and **Apache POI**.

Every record, table, alert, calendar day, report, and dashboard statistic is persisted in and retrieved live from **MongoDB Atlas**. There is zero hardcoded, mock, or in-memory application data.

---

## Key Features

- **Role-Based Access Control (RBAC)**: `ADMIN`, `TEACHER`, and `STUDENT` roles with BCrypt password hashing (cost 12), CSRF protection, session management, and access-denied handling.
- **Data Isolation**:
  - **Students** can only view their own attendance, calendar, class timetable, notifications, leave requests, and QR check-in.
  - **Teachers** can only access their assigned classes and subjects.
  - **Admins** manage the entire system.
- **Daily Attendance**: Mark `PRESENT`, `ABSENT`, and `LATE` statuses per class/subject/date/session with bulk helpers (`All Present` / `All Absent`), duplicate prevention via unique MongoDB compound indexes, and holiday blocking.
- **Attendance Editing & Audit History**: Every attendance edit requires a reason, appends an `AttendanceHistoryEntry` inside the document, writes an entry to `activity_logs`, and notifies the student.
- **Accurate Attendance Calculations**:
  $$\text{Attendance \%} = \frac{\text{PRESENT} + \text{LATE}}{\text{Conducted Sessions}} \times 100$$
  - Dates in `holidays` are excluded for everyone.
  - Sessions covered by a student's `APPROVED` leave request are excluded from that student's denominator.
  - Zero conducted sessions safely display `N/A` (no division by zero).
- **Secure Time-Limited QR Attendance (ZXing)**:
  - Cryptographically random token (`SecureRandom`, 256-bit) stored **only as SHA-256 hash** in MongoDB (`qr_sessions`).
  - Configurable expiry (1–30 min), optional late-threshold window, live scanned-student counter, and manual close button.
  - Server-side ZXing PNG generation + browser camera scanner (`html5-qrcode`) + 6-character short-code fallback.
- **Leave Requests & Approval**: Student submission, teacher/admin approval or rejection with remarks, real-time notifications, and automatic exclusion from attendance denominator upon approval.
- **Timetable Management**: Weekly schedule (Monday–Saturday) with class & teacher conflict detection.
- **Attendance Calendar & Holidays**: Color-coded monthly calendar displaying live MongoDB sessions, approved leaves, and holidays.
- **Low Attendance Alerts & Notifications**: Automatic in-app alerts when attendance drops below threshold (default `75.0%`), cooldown deduplication, and on-demand scan button.
- **Analytics Dashboard**: 100% MongoDB-derived Chart.js visualizations (14-day trend line, today's breakdown doughnut, class comparison bar chart, student subject chart).
- **PDF & Excel Reports**:
  - **OpenPDF**: Class summary PDF (A4 landscape) & Individual student PDF report.
  - **Apache POI**: Class summary `.xlsx`, detailed records `.xlsx`, and student `.xlsx` exports.
- **Optional Seed-Data Utility**: Disabled by default. Load demonstration records explicitly via `--spring.profiles.active=seed` (with `SAMS_DEMO_PASSWORD`) or from **Admin → Settings & DB** on an empty dataset.

---

## MongoDB Atlas Collections (12)

| Collection | Purpose |
|---|---|
| `users` | Login accounts, BCrypt hashes, roles, enabled flag, last login |
| `students` | Student profiles, roll numbers, class reference, guardian details |
| `teachers` | Teacher profiles, employee IDs, assigned classes & subjects |
| `classes` | Class/section records, academic year, class teacher, subject IDs |
| `subjects` | Subject codes, credits, primary teacher, assigned classes |
| `attendance` | Session attendance records with embedded `history` audit trail |
| `timetables` | Weekly class lecture schedule slots |
| `leave_requests` | Student leave requests and approval workflow metadata |
| `holidays` | Institutional/national holidays excluded from attendance |
| `qr_sessions` | Time-limited QR sessions (SHA-256 token hashes & scanned IDs) |
| `activity_logs` | System-wide audit trail of logins, CRUD, edits, exports |
| `notifications` | Persistent in-app alerts & leave/attendance notifications |

See [docs/MONGODB_INDEXES.md](docs/MONGODB_INDEXES.md) for the complete index specification.

---

## Prerequisites

- **Java 21+** (Project compiles with `--release 21`)
- **Apache Maven 3.9+**
- **MongoDB Atlas cluster** (M0 free tier works great)
- **VS Code** with *Extension Pack for Java* and *Spring Boot Extension Pack* (recommended in `.vscode/extensions.json`)

---

## Environment Configuration (Never Hardcode Secrets)

1. Copy `.env.example` to `atlas-credentials.env` (already ignored by `.gitignore`):
   ```bash
   cp .env.example atlas-credentials.env
   ```
2. Set your MongoDB Atlas connection string:
   ```bash
   MONGODB_URI="mongodb+srv://<db_user>:<db_password>@<cluster>.mongodb.net/?retryWrites=true&w=majority"
   MONGODB_DATABASE="sams_db"
   ```
3. **Atlas Network Access**: In MongoDB Atlas → *Network Access*, allow your current IP address (or `0.0.0.0/0` only for temporary testing).
4. **Optional first-run admin env vars**: If you want an admin created automatically on startup instead of using the browser `/setup` wizard, also set:
   ```bash
   SAMS_ADMIN_USERNAME="admin"
   SAMS_ADMIN_PASSWORD="YourStrongPassword@123"
   SAMS_ADMIN_EMAIL="admin@college.edu"
   ```

---

## Running the Project

### Option 1: Helper Script (macOS / Linux)
```bash
cd SAMS
./run.sh
```
To run with the optional seed profile (also export `SAMS_DEMO_PASSWORD`):
```bash
SAMS_DEMO_PASSWORD="DemoPassword@123" ./run.sh --seed
```

### Option 2: Helper Script (Windows)
```bat
cd SAMS
run.bat
```

### Option 3: Manual Maven Command
```bash
set -a
source atlas-credentials.env
set +a
mvn spring-boot:run
```

### Option 4: Run in VS Code
1. Open the `SAMS` folder in VS Code.
2. Install recommended extensions (*Extension Pack for Java*, *Spring Boot Extension Pack*).
3. Open **Run and Debug** (`Ctrl+Shift+D` / `Cmd+Shift+D`).
4. Select **Run SAMS (MongoDB Atlas)** from `.vscode/launch.json` (automatically loads `atlas-credentials.env`).
5. Press **F5**.

### First-Run Setup
1. Open [http://localhost:8080](http://localhost:8080).
2. If no `ADMIN` account exists in MongoDB, you are redirected to `/setup`.
3. Create your initial Administrator account (password stored securely with BCrypt).
4. Sign in at `/login`. Once an admin exists, `/setup` is permanently disabled.

---

## Running Automated Tests

```bash
mvn test
```

Latest test suite covers:
- Attendance calculation rules (PRESENT + LATE, holidays, approved leaves, zero sessions, aggregates)
- QR session security (SHA-256 hashing, ZXing PNG generation, expiry, late window, class mismatch, duplicate prevention)
- Leave request workflow & validation
- Timetable conflict detection (class & teacher overlaps)
- Attendance holiday blocking & audit trail logging
- BCrypt password hashing verification
- Spring Security RBAC route authorization (MockMvc)
- OpenPDF & Apache POI report generation

---

## Documentation

- [College Project Documentation](docs/COLLEGE_PROJECT_DOCUMENTATION.md) — Abstract, Architecture, ER/Schema Diagrams, Security Design, Testing, Viva Q&A
- [MongoDB Indexes Reference](docs/MONGODB_INDEXES.md) — Unique & query indexes created across all 12 collections
