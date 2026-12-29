package com.sams.service;

import com.sams.config.AppProperties;
import com.sams.model.*;
import com.sams.model.enums.AttendanceStatus;
import com.sams.model.enums.LeaveStatus;
import com.sams.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private StudentRepository studentRepository;
    @Mock private ClassRoomRepository classRoomRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private AttendanceRepository attendanceRepository;
    @Mock private LeaveRequestRepository leaveRequestRepository;
    @Mock private HolidayService holidayService;
    @Mock private AttendanceService attendanceService;

    @Test
    void generatesValidPdfAndExcelBytes() {
        AppProperties props = new AppProperties();
        props.setInstitutionName("Test College");
        ReportService reportService = new ReportService(
                studentRepository, classRoomRepository, subjectRepository,
                attendanceRepository, leaveRequestRepository, holidayService,
                new AttendanceCalculationService(props), attendanceService, props);

        ClassRoom c = new ClassRoom();
        c.setId("c1"); c.setName("B.Tech CS"); c.setSection("A"); c.setAcademicYear("2026-27");
        Student s = new Student();
        s.setId("st1"); s.setRollNumber("CS001"); s.setFirstName("Aarav"); s.setLastName("Patel");
        s.setEmail("aarav@college.edu"); s.setClassId("c1");
        Attendance a = new Attendance();
        a.setStudentId("st1"); a.setClassId("c1"); a.setSubjectId("sub1");
        a.setDate(LocalDate.of(2026, 3, 1)); a.setSessionNumber(1); a.setStatus(AttendanceStatus.PRESENT);

        when(classRoomRepository.findById("c1")).thenReturn(Optional.of(c));
        when(studentRepository.findByClassIdAndActiveTrueOrderByRollNumberAsc("c1")).thenReturn(List.of(s));
        when(attendanceRepository.findByClassIdAndDateBetweenOrderByDateAsc(any(), any(), any())).thenReturn(List.of(a));
        when(holidayService.getAllHolidayDates()).thenReturn(Set.of());
        when(leaveRequestRepository.findByStudentIdAndStatus("st1", LeaveStatus.APPROVED)).thenReturn(List.of());

        byte[] pdf = reportService.generateClassSummaryPdf("c1", null, null, null);
        assertTrue(pdf.length > 500);
        assertEquals('%', (char) pdf[0]);
        assertEquals('P', (char) pdf[1]);
        assertEquals('D', (char) pdf[2]);
        assertEquals('F', (char) pdf[3]);

        byte[] xlsx = reportService.generateClassSummaryExcel("c1", null, null, null);
        assertTrue(xlsx.length > 1000);
        assertEquals('P', (char) xlsx[0]); // OOXML zip magic header PK
        assertEquals('K', (char) xlsx[1]);
    }
}
