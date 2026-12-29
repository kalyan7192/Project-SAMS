# MongoDB Indexes Reference

All indexes are created deterministically on application startup by `com.sams.config.MongoIndexInitializer`.

| Collection | Index Name | Keys | Options | Purpose |
|---|---|---|---|---|
| `users` | `uk_users_username` | `{ username: 1 }` | `unique` | Prevent duplicate usernames |
| `users` | `uk_users_email` | `{ email: 1 }` | `unique, sparse` | Prevent duplicate emails |
| `users` | `idx_users_role` | `{ role: 1 }` | — | Fast role counts & lookups |
| `students` | `uk_students_roll` | `{ rollNumber: 1 }` | `unique` | Unique student roll number |
| `students` | `uk_students_user` | `{ userId: 1 }` | `unique` | 1:1 link to `users` |
| `students` | `idx_students_class` | `{ classId: 1 }` | — | Fast class roster lookup |
| `teachers` | `uk_teachers_emp` | `{ employeeId: 1 }` | `unique` | Unique teacher employee ID |
| `teachers` | `uk_teachers_user` | `{ userId: 1 }` | `unique` | 1:1 link to `users` |
| `classes` | `uk_classes_name_section_year` | `{ name: 1, section: 1, academicYear: 1 }` | `unique` | Prevent duplicate class sections |
| `subjects` | `uk_subjects_code` | `{ code: 1 }` | `unique` | Unique subject code |
| `subjects` | `idx_subjects_classes` | `{ classIds: 1 }` | — | Subjects assigned to a class |
| `attendance` | `uk_attendance_session` | `{ studentId: 1, classId: 1, subjectId: 1, date: 1, sessionNumber: 1 }` | `unique` | Enforce attendance session uniqueness |
| `attendance` | `idx_attendance_class_subject_date` | `{ classId: 1, subjectId: 1, date: -1 }` | — | Class/subject report filtering |
| `attendance` | `idx_attendance_student_date` | `{ studentId: 1, date: -1 }` | — | Student dashboard & history |
| `attendance` | `idx_attendance_date` | `{ date: -1 }` | — | Daily analytics queries |
| `timetables` | `uk_timetable_class_slot` | `{ classId: 1, dayOfWeek: 1, startTime: 1 }` | `unique` | Prevent duplicate class slots |
| `timetables` | `idx_timetable_teacher_slot` | `{ teacherId: 1, dayOfWeek: 1, startTime: 1 }` | — | Teacher schedule lookup |
| `leave_requests` | `idx_leave_student_status` | `{ studentId: 1, status: 1 }` | — | Approved leave calculation lookup |
| `leave_requests` | `idx_leave_class_status` | `{ classId: 1, status: 1 }` | — | Teacher approval queue |
| `leave_requests` | `idx_leave_dates` | `{ startDate: 1, endDate: 1 }` | — | Date-range queries |
| `holidays` | `uk_holidays_date` | `{ date: 1 }` | `unique` | One holiday entry per date |
| `qr_sessions` | `uk_qr_token_hash` | `{ tokenHash: 1 }` | `unique` | Fast secure token verification |
| `qr_sessions` | `idx_qr_expires` | `{ expiresAt: -1 }` | — | Active session counting |
| `qr_sessions` | `idx_qr_class_subject_date` | `{ classId: 1, subjectId: 1, date: -1 }` | — | Session history queries |
| `activity_logs` | `idx_activity_timestamp` | `{ timestamp: -1 }` | — | Recent audit trail listing |
| `activity_logs` | `idx_activity_entity` | `{ entityType: 1, entityId: 1 }` | — | Entity audit history |
| `notifications` | `idx_notif_recipient_read_created` | `{ recipientUserId: 1, read: 1, createdAt: -1 }` | — | Fast unread badge & inbox |
