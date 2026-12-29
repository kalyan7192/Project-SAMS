package com.sams.service;

import com.sams.model.*;
import com.sams.model.embedded.AttendanceHistoryEntry;
import com.sams.model.enums.*;
import com.sams.repository.*;
import com.sams.util.DateTimeUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Explicit, optional sample data generator for demonstrations and testing.
 * NEVER runs automatically in normal mode.
 * Triggered only via `--spring.profiles.active=seed` or Admin UI `/admin/seed`.
 */
@Service
public class SeedDataService {

    public record SeedResult(int classes, int subjects, int teachers, int students,
                             int timetables, int holidays, int attendanceRecords, int leaves, String message) {}

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final TimetableRepository timetableRepository;
    private final HolidayRepository holidayRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final PasswordEncoder passwordEncoder;

    public SeedDataService(UserRepository userRepository,
                           StudentRepository studentRepository,
                           TeacherRepository teacherRepository,
                           ClassRoomRepository classRoomRepository,
                           SubjectRepository subjectRepository,
                           TimetableRepository timetableRepository,
                           HolidayRepository holidayRepository,
                           AttendanceRepository attendanceRepository,
                           LeaveRequestRepository leaveRequestRepository,
                           NotificationService notificationService,
                           ActivityLogService activityLogService,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.timetableRepository = timetableRepository;
        this.holidayRepository = holidayRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.passwordEncoder = passwordEncoder;
    }

    public SeedResult loadSampleData(String demoPassword) {
        if (studentRepository.count() > 0 || classRoomRepository.count() > 0 || teacherRepository.count() > 0) {
            return new SeedResult(0, 0, 0, 0, 0, 0, 0, 0,
                    "Skipped: database already contains academic records. Seed utility only runs on an empty academic dataset.");
        }

        String encodedPwd = passwordEncoder.encode(demoPassword);

        // 1. Create sample classes
        ClassRoom btechCsA = new ClassRoom();
        btechCsA.setName("B.Tech CS Sem 4");
        btechCsA.setSection("A");
        btechCsA.setDepartment("Computer Science");
        btechCsA.setSemester(4);
        btechCsA.setAcademicYear("2026-27");
        btechCsA.setCapacity(60);
        btechCsA = classRoomRepository.save(btechCsA);

        ClassRoom bcaSem2 = new ClassRoom();
        bcaSem2.setName("BCA Sem 2");
        bcaSem2.setSection("A");
        bcaSem2.setDepartment("Computer Applications");
        bcaSem2.setSemester(2);
        bcaSem2.setAcademicYear("2026-27");
        bcaSem2.setCapacity(50);
        bcaSem2 = classRoomRepository.save(bcaSem2);

        // 2. Create sample teachers
        Teacher t1 = createTeacher("EMP101", "prof.sharma", "Priya", "Sharma",
                "priya.sharma@college.edu", "Computer Science", "Associate Professor", encodedPwd,
                List.of(btechCsA.getId()));
        Teacher t2 = createTeacher("EMP102", "prof.verma", "Rajesh", "Verma",
                "rajesh.verma@college.edu", "Computer Applications", "Assistant Professor", encodedPwd,
                List.of(btechCsA.getId(), bcaSem2.getId()));

        btechCsA.setClassTeacherId(t1.getId());
        bcaSem2.setClassTeacherId(t2.getId());

        // 3. Create sample subjects
        Subject subDsa = createSubject("CS401", "Data Structures & Algorithms", "Computer Science", 4, 4,
                t1.getId(), List.of(btechCsA.getId()));
        Subject subDbms = createSubject("CS402", "Database Management Systems", "Computer Science", 4, 4,
                t2.getId(), List.of(btechCsA.getId()));
        Subject subJava = createSubject("CS403", "Java & Spring Boot Lab", "Computer Science", 4, 3,
                t1.getId(), List.of(btechCsA.getId()));
        Subject subWeb = createSubject("CA201", "Web Technologies", "Computer Applications", 2, 3,
                t2.getId(), List.of(bcaSem2.getId()));

        btechCsA.setSubjectIds(List.of(subDsa.getId(), subDbms.getId(), subJava.getId()));
        bcaSem2.setSubjectIds(List.of(subWeb.getId()));
        classRoomRepository.save(btechCsA);
        classRoomRepository.save(bcaSem2);

        t1.setAssignedSubjectIds(List.of(subDsa.getId(), subJava.getId()));
        t2.setAssignedSubjectIds(List.of(subDbms.getId(), subWeb.getId()));
        teacherRepository.save(t1);
        teacherRepository.save(t2);

        // 4. Create sample students
        List<Student> csStudents = List.of(
                createStudent("CS2026-001", "stu.aarav", "Aarav", "Patel", "aarav.patel@college.edu", btechCsA, encodedPwd),
                createStudent("CS2026-002", "stu.diya", "Diya", "Nair", "diya.nair@college.edu", btechCsA, encodedPwd),
                createStudent("CS2026-003", "stu.rohan", "Rohan", "Kulkarni", "rohan.k@college.edu", btechCsA, encodedPwd),
                createStudent("CS2026-004", "stu.meera", "Meera", "Iyer", "meera.iyer@college.edu", btechCsA, encodedPwd),
                createStudent("CS2026-005", "stu.kabir", "Kabir", "Singh", "kabir.singh@college.edu", btechCsA, encodedPwd)
        );
        List<Student> bcaStudents = List.of(
                createStudent("BCA2026-001", "stu.ananya", "Ananya", "Rao", "ananya.rao@college.edu", bcaSem2, encodedPwd),
                createStudent("BCA2026-002", "stu.vivaan", "Vivaan", "Das", "vivaan.das@college.edu", bcaSem2, encodedPwd)
        );

        // 5. Timetables
        int ttCount = 0;
        ttCount += saveSlot(btechCsA.getId(), subDsa.getId(), t1.getId(), DayOfWeek.MONDAY, "09:00", "10:00", "LH-101", 1);
        ttCount += saveSlot(btechCsA.getId(), subDbms.getId(), t2.getId(), DayOfWeek.MONDAY, "10:15", "11:15", "LH-102", 2);
        ttCount += saveSlot(btechCsA.getId(), subJava.getId(), t1.getId(), DayOfWeek.TUESDAY, "09:00", "11:00", "Lab-3", 1);
        ttCount += saveSlot(btechCsA.getId(), subDsa.getId(), t1.getId(), DayOfWeek.WEDNESDAY, "09:00", "10:00", "LH-101", 1);
        ttCount += saveSlot(btechCsA.getId(), subDbms.getId(), t2.getId(), DayOfWeek.THURSDAY, "11:30", "12:30", "LH-102", 1);
        ttCount += saveSlot(btechCsA.getId(), subJava.getId(), t1.getId(), DayOfWeek.FRIDAY, "09:00", "10:00", "Lab-3", 1);
        ttCount += saveSlot(bcaSem2.getId(), subWeb.getId(), t2.getId(), DayOfWeek.MONDAY, "11:30", "12:30", "LH-204", 1);
        ttCount += saveSlot(bcaSem2.getId(), subWeb.getId(), t2.getId(), DayOfWeek.WEDNESDAY, "10:15", "11:15", "LH-204", 1);

        // 6. Holidays
        LocalDate today = DateTimeUtil.today("Asia/Kolkata");
        int holCount = 0;
        holCount += saveHoliday(today.minusDays(12), "Founders Day", "Annual college foundation holiday");
        holCount += saveHoliday(today.plusDays(14), "Semester Break Day", "Scheduled departmental break");

        // 7. Attendance records over recent weekdays (excludes Sundays & holidays)
        int attCount = 0;
        LocalDate cursor = today.minusDays(20);
        int dayIdx = 0;
        while (!cursor.isAfter(today)) {
            if (cursor.getDayOfWeek() != DayOfWeek.SUNDAY && !holidayRepository.existsByDate(cursor)) {
                for (int sIdx = 0; sIdx < csStudents.size(); sIdx++) {
                    Student st = csStudents.get(sIdx);
                    // Make student index 4 (Kabir) intentionally low attendance to demonstrate alert feature
                    AttendanceStatus st1 = computePattern(sIdx, dayIdx, 0);
                    AttendanceStatus st2 = computePattern(sIdx, dayIdx, 1);
                    attCount += saveAttendance(st, btechCsA.getId(), subDsa.getId(), t1.getId(), cursor, 1, st1);
                    attCount += saveAttendance(st, btechCsA.getId(), subDbms.getId(), t2.getId(), cursor, 2, st2);
                }
                for (int bIdx = 0; bIdx < bcaStudents.size(); bIdx++) {
                    Student st = bcaStudents.get(bIdx);
                    AttendanceStatus stWeb = (bIdx == 0 && dayIdx % 6 == 0) ? AttendanceStatus.LATE : AttendanceStatus.PRESENT;
                    attCount += saveAttendance(st, bcaSem2.getId(), subWeb.getId(), t2.getId(), cursor, 1, stWeb);
                }
                dayIdx++;
            }
            cursor = cursor.plusDays(1);
        }

        // 8. Leave Requests (one approved, one pending)
        LeaveRequest approved = new LeaveRequest();
        approved.setStudentId(csStudents.get(1).getId());
        approved.setClassId(btechCsA.getId());
        approved.setStartDate(today.minusDays(5));
        approved.setEndDate(today.minusDays(4));
        approved.setReason("Medical checkup and recovery");
        approved.setStatus(LeaveStatus.APPROVED);
        approved.setReviewedByUsername("prof.sharma");
        approved.setReviewedAt(Instant.now());
        approved.setReviewRemarks("Medical certificate verified");
        leaveRequestRepository.save(approved);

        LeaveRequest pending = new LeaveRequest();
        pending.setStudentId(csStudents.get(0).getId());
        pending.setClassId(btechCsA.getId());
        pending.setStartDate(today.plusDays(2));
        pending.setEndDate(today.plusDays(3));
        pending.setReason("Attending inter-college hackathon");
        pending.setStatus(LeaveStatus.PENDING);
        leaveRequestRepository.save(pending);

        notificationService.create(t1.getUserId(), "Sample Data Loaded",
                "Optional demonstration records have been created in MongoDB.",
                NotificationType.SYSTEM, "SEED", "DEMO", "/dashboard");

        activityLogService.log("SEED_DATA_LOADED", "SYSTEM", "DEMO",
                "Loaded explicit sample dataset: 2 classes, 4 subjects, 2 teachers, 7 students, " + attCount + " attendance records");

        return new SeedResult(2, 4, 2, 7, ttCount, holCount, attCount, 2,
                "Sample dataset loaded into MongoDB successfully.");
    }

    private Teacher createTeacher(String empId, String username, String first, String last,
                                  String email, String dept, String designation, String encodedPwd,
                                  List<String> classIds) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setFullName(first + " " + last);
        u.setRole(Role.TEACHER);
        u.setPasswordHash(encodedPwd);
        u.setEnabled(true);
        u = userRepository.save(u);

        Teacher t = new Teacher();
        t.setUserId(u.getId());
        t.setEmployeeId(empId);
        t.setFirstName(first);
        t.setLastName(last);
        t.setEmail(email);
        t.setDepartment(dept);
        t.setDesignation(designation);
        t.setAssignedClassIds(classIds);
        return teacherRepository.save(t);
    }

    private Subject createSubject(String code, String name, String dept, int sem, int credits,
                                  String teacherId, List<String> classIds) {
        Subject s = new Subject();
        s.setCode(code);
        s.setName(name);
        s.setDepartment(dept);
        s.setSemester(sem);
        s.setCredits(credits);
        s.setTeacherId(teacherId);
        s.setClassIds(classIds);
        return subjectRepository.save(s);
    }

    private Student createStudent(String roll, String username, String first, String last,
                                  String email, ClassRoom cls, String encodedPwd) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setFullName(first + " " + last);
        u.setRole(Role.STUDENT);
        u.setPasswordHash(encodedPwd);
        u.setEnabled(true);
        u = userRepository.save(u);

        Student s = new Student();
        s.setUserId(u.getId());
        s.setRollNumber(roll);
        s.setFirstName(first);
        s.setLastName(last);
        s.setEmail(email);
        s.setClassId(cls.getId());
        s.setDepartment(cls.getDepartment());
        s.setSemester(cls.getSemester());
        s.setAdmissionDate(LocalDate.now().minusMonths(6));
        return studentRepository.save(s);
    }

    private int saveSlot(String classId, String subjectId, String teacherId,
                         DayOfWeek day, String start, String end, String room, int sessionNum) {
        Timetable tt = new Timetable();
        tt.setClassId(classId);
        tt.setSubjectId(subjectId);
        tt.setTeacherId(teacherId);
        tt.setDayOfWeek(day);
        tt.setStartTime(start);
        tt.setEndTime(end);
        tt.setRoom(room);
        tt.setSessionNumber(sessionNum);
        timetableRepository.save(tt);
        return 1;
    }

    private int saveHoliday(LocalDate date, String name, String desc) {
        if (holidayRepository.existsByDate(date)) return 0;
        Holiday h = new Holiday();
        h.setDate(date);
        h.setName(name);
        h.setDescription(desc);
        h.setType("INSTITUTIONAL");
        h.setCreatedByUsername("seed");
        holidayRepository.save(h);
        return 1;
    }

    private int saveAttendance(Student s, String classId, String subjectId, String teacherId,
                               LocalDate date, int sessionNum, AttendanceStatus status) {
        Attendance a = new Attendance();
        a.setStudentId(s.getId());
        a.setClassId(classId);
        a.setSubjectId(subjectId);
        a.setTeacherId(teacherId);
        a.setDate(date);
        a.setSessionNumber(sessionNum);
        a.setStatus(status);
        a.setSource(AttendanceSource.MANUAL);
        a.setMarkedByUsername("seed");
        a.setMarkedAt(Instant.now());
        a.addHistoryEntry(new AttendanceHistoryEntry(
                null, status, null, "seed", Instant.now(), "Initial seed record", AttendanceSource.MANUAL));
        attendanceRepository.save(a);
        return 1;
    }

    private AttendanceStatus computePattern(int studentIdx, int dayIdx, int slotOffset) {
        int val = (dayIdx * 3 + studentIdx * 2 + slotOffset) % 10;
        if (studentIdx == 4) { // Low attendance demo student
            return val < 5 ? AttendanceStatus.ABSENT : (val == 5 ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);
        }
        if (studentIdx == 2) { // Borderline student
            return val < 3 ? AttendanceStatus.ABSENT : (val == 3 ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);
        }
        return val == 0 ? AttendanceStatus.ABSENT : (val == 1 ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);
    }
}
