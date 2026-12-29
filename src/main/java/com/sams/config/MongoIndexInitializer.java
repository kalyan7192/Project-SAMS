package com.sams.config;

import com.sams.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class MongoIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MongoIndexInitializer.class);

    private final MongoTemplate mongoTemplate;

    public MongoIndexInitializer(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            ensureIndexes();
            log.info("MongoDB indexes verified across all 12 SAMS collections.");
        } catch (Exception ex) {
            log.warn("Could not verify all MongoDB indexes on startup: {}", ex.getMessage());
        }
    }

    public void ensureIndexes() {
        // users
        IndexOperations userIdx = mongoTemplate.indexOps(User.class);
        userIdx.ensureIndex(new Index().on("username", Sort.Direction.ASC).unique().named("uk_users_username"));
        userIdx.ensureIndex(new Index().on("email", Sort.Direction.ASC).unique().sparse().named("uk_users_email"));
        userIdx.ensureIndex(new Index().on("role", Sort.Direction.ASC).named("idx_users_role"));

        // students
        IndexOperations studentIdx = mongoTemplate.indexOps(Student.class);
        studentIdx.ensureIndex(new Index().on("rollNumber", Sort.Direction.ASC).unique().named("uk_students_roll"));
        studentIdx.ensureIndex(new Index().on("userId", Sort.Direction.ASC).unique().named("uk_students_user"));
        studentIdx.ensureIndex(new Index().on("classId", Sort.Direction.ASC).named("idx_students_class"));

        // teachers
        IndexOperations teacherIdx = mongoTemplate.indexOps(Teacher.class);
        teacherIdx.ensureIndex(new Index().on("employeeId", Sort.Direction.ASC).unique().named("uk_teachers_emp"));
        teacherIdx.ensureIndex(new Index().on("userId", Sort.Direction.ASC).unique().named("uk_teachers_user"));

        // classes
        IndexOperations classIdx = mongoTemplate.indexOps(ClassRoom.class);
        classIdx.ensureIndex(new Index()
                .on("name", Sort.Direction.ASC)
                .on("section", Sort.Direction.ASC)
                .on("academicYear", Sort.Direction.ASC)
                .unique()
                .named("uk_classes_name_section_year"));

        // subjects
        IndexOperations subjectIdx = mongoTemplate.indexOps(Subject.class);
        subjectIdx.ensureIndex(new Index().on("code", Sort.Direction.ASC).unique().named("uk_subjects_code"));
        subjectIdx.ensureIndex(new Index().on("classIds", Sort.Direction.ASC).named("idx_subjects_classes"));

        // attendance (critical uniqueness constraint preventing duplicate student-session records)
        IndexOperations attIdx = mongoTemplate.indexOps(Attendance.class);
        attIdx.ensureIndex(new Index()
                .on("studentId", Sort.Direction.ASC)
                .on("classId", Sort.Direction.ASC)
                .on("subjectId", Sort.Direction.ASC)
                .on("date", Sort.Direction.ASC)
                .on("sessionNumber", Sort.Direction.ASC)
                .unique()
                .named("uk_attendance_session"));
        attIdx.ensureIndex(new Index()
                .on("classId", Sort.Direction.ASC)
                .on("subjectId", Sort.Direction.ASC)
                .on("date", Sort.Direction.DESC)
                .named("idx_attendance_class_subject_date"));
        attIdx.ensureIndex(new Index()
                .on("studentId", Sort.Direction.ASC)
                .on("date", Sort.Direction.DESC)
                .named("idx_attendance_student_date"));
        attIdx.ensureIndex(new Index()
                .on("date", Sort.Direction.DESC)
                .named("idx_attendance_date"));

        // timetables
        IndexOperations ttIdx = mongoTemplate.indexOps(Timetable.class);
        ttIdx.ensureIndex(new Index()
                .on("classId", Sort.Direction.ASC)
                .on("dayOfWeek", Sort.Direction.ASC)
                .on("startTime", Sort.Direction.ASC)
                .unique()
                .named("uk_timetable_class_slot"));
        ttIdx.ensureIndex(new Index()
                .on("teacherId", Sort.Direction.ASC)
                .on("dayOfWeek", Sort.Direction.ASC)
                .on("startTime", Sort.Direction.ASC)
                .named("idx_timetable_teacher_slot"));

        // leave_requests
        IndexOperations leaveIdx = mongoTemplate.indexOps(LeaveRequest.class);
        leaveIdx.ensureIndex(new Index()
                .on("studentId", Sort.Direction.ASC)
                .on("status", Sort.Direction.ASC)
                .named("idx_leave_student_status"));
        leaveIdx.ensureIndex(new Index()
                .on("classId", Sort.Direction.ASC)
                .on("status", Sort.Direction.ASC)
                .named("idx_leave_class_status"));
        leaveIdx.ensureIndex(new Index()
                .on("startDate", Sort.Direction.ASC)
                .on("endDate", Sort.Direction.ASC)
                .named("idx_leave_dates"));

        // holidays
        IndexOperations holidayIdx = mongoTemplate.indexOps(Holiday.class);
        holidayIdx.ensureIndex(new Index().on("date", Sort.Direction.ASC).unique().named("uk_holidays_date"));

        // qr_sessions
        IndexOperations qrIdx = mongoTemplate.indexOps(QrSession.class);
        qrIdx.ensureIndex(new Index().on("tokenHash", Sort.Direction.ASC).unique().named("uk_qr_token_hash"));
        qrIdx.ensureIndex(new Index().on("expiresAt", Sort.Direction.DESC).named("idx_qr_expires"));
        qrIdx.ensureIndex(new Index()
                .on("classId", Sort.Direction.ASC)
                .on("subjectId", Sort.Direction.ASC)
                .on("date", Sort.Direction.DESC)
                .named("idx_qr_class_subject_date"));

        // activity_logs
        IndexOperations logIdx = mongoTemplate.indexOps(ActivityLog.class);
        logIdx.ensureIndex(new Index().on("timestamp", Sort.Direction.DESC).named("idx_activity_timestamp"));
        logIdx.ensureIndex(new Index()
                .on("entityType", Sort.Direction.ASC)
                .on("entityId", Sort.Direction.ASC)
                .named("idx_activity_entity"));

        // notifications
        IndexOperations notifIdx = mongoTemplate.indexOps(Notification.class);
        notifIdx.ensureIndex(new Index()
                .on("recipientUserId", Sort.Direction.ASC)
                .on("read", Sort.Direction.ASC)
                .on("createdAt", Sort.Direction.DESC)
                .named("idx_notif_recipient_read_created"));
    }
}
