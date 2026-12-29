package com.sams.service;

import com.sams.exception.ResourceNotFoundException;
import com.sams.model.ClassRoom;
import com.sams.model.Student;
import com.sams.model.Subject;
import com.sams.model.Teacher;
import com.sams.model.enums.Role;
import com.sams.repository.ClassRoomRepository;
import com.sams.repository.StudentRepository;
import com.sams.repository.SubjectRepository;
import com.sams.repository.TeacherRepository;
import com.sams.security.CustomUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AccessControlService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;

    public AccessControlService(StudentRepository studentRepository,
                                TeacherRepository teacherRepository,
                                ClassRoomRepository classRoomRepository,
                                SubjectRepository subjectRepository) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
    }

    public Student requireStudentProfile(CustomUserDetails user) {
        return studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No student profile linked to user: " + user.getUsername()));
    }

    public Teacher requireTeacherProfile(CustomUserDetails user) {
        return teacherRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No teacher profile linked to user: " + user.getUsername()));
    }

    public Set<String> getAssignedClassIdsForTeacher(Teacher teacher) {
        Set<String> ids = new LinkedHashSet<>();
        if (teacher.getAssignedClassIds() != null) {
            ids.addAll(teacher.getAssignedClassIds());
        }
        for (ClassRoom c : classRoomRepository.findByClassTeacherId(teacher.getId())) {
            ids.add(c.getId());
        }
        for (Subject s : subjectRepository.findByTeacherIdAndActiveTrueOrderByCodeAsc(teacher.getId())) {
            if (s.getClassIds() != null) {
                ids.addAll(s.getClassIds());
            }
        }
        return ids;
    }

    public Set<String> getAssignedSubjectIdsForTeacher(Teacher teacher) {
        Set<String> ids = new LinkedHashSet<>();
        if (teacher.getAssignedSubjectIds() != null) {
            ids.addAll(teacher.getAssignedSubjectIds());
        }
        for (Subject s : subjectRepository.findByTeacherIdAndActiveTrueOrderByCodeAsc(teacher.getId())) {
            ids.add(s.getId());
        }
        return ids;
    }

    public void assertCanAccessClass(CustomUserDetails user, String classId) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = requireTeacherProfile(user);
            if (!getAssignedClassIdsForTeacher(teacher).contains(classId)) {
                throw new AccessDeniedException("You are not assigned to this class.");
            }
            return;
        }
        if (user.getRole() == Role.STUDENT) {
            Student student = requireStudentProfile(user);
            if (!Objects.equals(student.getClassId(), classId)) {
                throw new AccessDeniedException("Students can only access their own class data.");
            }
            return;
        }
        throw new AccessDeniedException("Access denied.");
    }

    public void assertCanManageClassSubject(CustomUserDetails user, String classId, String subjectId) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = requireTeacherProfile(user);
            Set<String> assignedClasses = getAssignedClassIdsForTeacher(teacher);
            Set<String> assignedSubjects = getAssignedSubjectIdsForTeacher(teacher);
            if (!assignedClasses.contains(classId)) {
                throw new AccessDeniedException("You are not assigned to this class.");
            }
            if (!assignedSubjects.isEmpty() && subjectId != null && !assignedSubjects.contains(subjectId)) {
                // Allow if teacher is the designated subject teacher OR class teacher
                ClassRoom classRoom = classRoomRepository.findById(classId).orElse(null);
                boolean isClassTeacher = classRoom != null && teacher.getId().equals(classRoom.getClassTeacherId());
                if (!isClassTeacher) {
                    throw new AccessDeniedException("You are not assigned to this subject.");
                }
            }
            return;
        }
        throw new AccessDeniedException("Only Administrators and assigned Teachers can perform this action.");
    }

    public void assertCanAccessStudent(CustomUserDetails user, String studentId) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (user.getRole() == Role.STUDENT) {
            if (!user.getId().equals(student.getUserId())) {
                throw new AccessDeniedException("You can only access your own records.");
            }
            return;
        }
        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = requireTeacherProfile(user);
            if (!getAssignedClassIdsForTeacher(teacher).contains(student.getClassId())) {
                throw new AccessDeniedException("This student is not in any of your assigned classes.");
            }
            return;
        }
        throw new AccessDeniedException("Access denied.");
    }

    public List<ClassRoom> getAccessibleClasses(CustomUserDetails user) {
        if (user.getRole() == Role.ADMIN) {
            return classRoomRepository.findByActiveTrueOrderByNameAscSectionAsc();
        }
        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = requireTeacherProfile(user);
            Set<String> classIds = getAssignedClassIdsForTeacher(teacher);
            if (classIds.isEmpty()) {
                return List.of();
            }
            return classRoomRepository.findByIdInAndActiveTrueOrderByNameAscSectionAsc(classIds);
        }
        if (user.getRole() == Role.STUDENT) {
            Student student = requireStudentProfile(user);
            return classRoomRepository.findById(student.getClassId()).map(List::of).orElse(List.of());
        }
        return List.of();
    }

    public List<Subject> getAccessibleSubjects(CustomUserDetails user, String classId) {
        List<Subject> classSubjects = (classId != null && !classId.isBlank())
                ? subjectRepository.findByClassIdsContainingAndActiveTrueOrderByCodeAsc(classId)
                : subjectRepository.findByActiveTrueOrderByCodeAsc();

        if (user.getRole() == Role.ADMIN || user.getRole() == Role.STUDENT) {
            return classSubjects;
        }
        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = requireTeacherProfile(user);
            Set<String> assignedSubjectIds = getAssignedSubjectIdsForTeacher(teacher);
            if (classId != null && !classId.isBlank()) {
                ClassRoom room = classRoomRepository.findById(classId).orElse(null);
                if (room != null && teacher.getId().equals(room.getClassTeacherId())) {
                    return classSubjects;
                }
            }
            return classSubjects.stream()
                    .filter(s -> assignedSubjectIds.contains(s.getId()) || teacher.getId().equals(s.getTeacherId()))
                    .toList();
        }
        return List.of();
    }
}
