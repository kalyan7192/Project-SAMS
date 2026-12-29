package com.sams.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.sams.config.AppProperties;
import com.sams.dto.AttendanceSummaryDto;
import com.sams.dto.SubjectAttendanceSummaryDto;
import com.sams.model.*;
import com.sams.model.enums.LeaveStatus;
import com.sams.repository.*;
import com.sams.util.DateTimeUtil;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final StudentRepository studentRepository;
    private final ClassRoomRepository classRoomRepository;
    private final SubjectRepository subjectRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final HolidayService holidayService;
    private final AttendanceCalculationService calculationService;
    private final AttendanceService attendanceService;
    private final AppProperties appProperties;

    public ReportService(StudentRepository studentRepository,
                         ClassRoomRepository classRoomRepository,
                         SubjectRepository subjectRepository,
                         AttendanceRepository attendanceRepository,
                         LeaveRequestRepository leaveRequestRepository,
                         HolidayService holidayService,
                         AttendanceCalculationService calculationService,
                         AttendanceService attendanceService,
                         AppProperties appProperties) {
        this.studentRepository = studentRepository;
        this.classRoomRepository = classRoomRepository;
        this.subjectRepository = subjectRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.holidayService = holidayService;
        this.calculationService = calculationService;
        this.attendanceService = attendanceService;
        this.appProperties = appProperties;
    }

    public byte[] generateClassSummaryPdf(String classId, String subjectId, LocalDate startDate, LocalDate endDate) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new IllegalArgumentException("Class not found"));
        Subject subject = (subjectId != null && !subjectId.isBlank())
                ? subjectRepository.findById(subjectId).orElse(null) : null;
        List<Student> students = studentRepository.findByClassIdAndActiveTrueOrderByRollNumberAsc(classId);
        List<Attendance> records = loadClassRecords(classId, subjectId, startDate, endDate);
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();
        Map<String, List<Attendance>> byStudent = records.stream()
                .collect(Collectors.groupingBy(Attendance::getStudentId));

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 32, 32, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            addPdfHeader(doc, "Class Attendance Summary Report",
                    classRoom.getDisplayName()
                            + (subject != null ? " | Subject: " + subject.getDisplayName() : " | All Subjects")
                            + formatDateRangeSuffix(startDate, endDate));

            PdfPTable table = new PdfPTable(new float[]{1.2f, 2.5f, 1.0f, 1.0f, 1.0f, 1.1f, 1.1f, 1.3f, 1.3f});
            table.setWidthPercentage(100);
            table.setSpacingBefore(10);

            String[] headers = {"Roll No", "Student Name", "Present", "Late", "Absent", "Leave Excl.", "Conducted", "Attendance %", "Status"};
            for (String h : headers) {
                table.addCell(createPdfHeaderCell(h));
            }

            double threshold = calculationService.getLowThreshold();
            for (Student s : students) {
                List<LeaveRequest> leaves = leaveRequestRepository.findByStudentIdAndStatus(s.getId(), LeaveStatus.APPROVED);
                AttendanceSummaryDto sum = calculationService.calculateForStudent(
                        byStudent.getOrDefault(s.getId(), List.of()), leaves, holidays);

                table.addCell(createPdfBodyCell(s.getRollNumber()));
                table.addCell(createPdfBodyCell(s.getFullName()));
                table.addCell(createPdfBodyCell(String.valueOf(sum.getPresentCount())));
                table.addCell(createPdfBodyCell(String.valueOf(sum.getLateCount())));
                table.addCell(createPdfBodyCell(String.valueOf(sum.getAbsentCount())));
                table.addCell(createPdfBodyCell(String.valueOf(sum.getApprovedLeaveSessions())));
                table.addCell(createPdfBodyCell(String.valueOf(sum.getConductedSessions())));
                table.addCell(createPdfBodyCell(sum.isHasConductedSessions() ? String.format("%.1f%%", sum.getPercentage()) : "N/A"));

                String statusText = !sum.isHasConductedSessions() ? "No Data"
                        : (sum.isLowAttendance() ? "LOW (<" + threshold + "%)" : "Satisfactory");
                PdfPCell statusCell = createPdfBodyCell(statusText);
                if (sum.isLowAttendance()) {
                    statusCell.setBackgroundColor(new Color(254, 226, 226));
                }
                table.addCell(statusCell);
            }

            doc.add(table);
            addPdfFooterNote(doc);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF report", e);
        }
    }

    public byte[] generateStudentPdf(String studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        ClassRoom classRoom = classRoomRepository.findById(student.getClassId()).orElse(null);
        AttendanceSummaryDto overall = attendanceService.getStudentOverallSummary(studentId);
        List<SubjectAttendanceSummaryDto> bySubject = attendanceService.getStudentSubjectSummaries(studentId);
        List<Attendance> recent = attendanceRepository.findByStudentIdOrderByDateDescSessionNumberDesc(studentId)
                .stream().limit(40).toList();
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            addPdfHeader(doc, "Individual Student Attendance Report",
                    student.getFullName() + " (" + student.getRollNumber() + ") | "
                            + (classRoom != null ? classRoom.getDisplayName() : ""));

            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
            Paragraph ov = new Paragraph(String.format(
                    "Overall Attendance: %s   |   Present: %d   |   Late: %d   |   Absent: %d   |   Approved Leave Excl.: %d   |   Conducted: %d",
                    overall.isHasConductedSessions() ? String.format("%.1f%%", overall.getPercentage()) : "N/A",
                    overall.getPresentCount(), overall.getLateCount(), overall.getAbsentCount(),
                    overall.getApprovedLeaveSessions(), overall.getConductedSessions()
            ), bold);
            ov.setSpacingBefore(8);
            ov.setSpacingAfter(12);
            doc.add(ov);

            PdfPTable subTable = new PdfPTable(new float[]{1.2f, 2.6f, 0.9f, 0.8f, 0.9f, 0.9f, 1.0f, 1.1f});
            subTable.setWidthPercentage(100);
            for (String h : new String[]{"Code", "Subject", "Present", "Late", "Absent", "Leave", "Conducted", "%"}) {
                subTable.addCell(createPdfHeaderCell(h));
            }
            for (SubjectAttendanceSummaryDto dto : bySubject) {
                AttendanceSummaryDto s = dto.getSummary();
                subTable.addCell(createPdfBodyCell(dto.getSubjectCode()));
                subTable.addCell(createPdfBodyCell(dto.getSubjectName()));
                subTable.addCell(createPdfBodyCell(String.valueOf(s.getPresentCount())));
                subTable.addCell(createPdfBodyCell(String.valueOf(s.getLateCount())));
                subTable.addCell(createPdfBodyCell(String.valueOf(s.getAbsentCount())));
                subTable.addCell(createPdfBodyCell(String.valueOf(s.getApprovedLeaveSessions())));
                subTable.addCell(createPdfBodyCell(String.valueOf(s.getConductedSessions())));
                subTable.addCell(createPdfBodyCell(s.isHasConductedSessions() ? String.format("%.1f%%", s.getPercentage()) : "N/A"));
            }
            doc.add(subTable);

            Paragraph recentTitle = new Paragraph("Recent Attendance Sessions (up to 40)", bold);
            recentTitle.setSpacingBefore(16);
            recentTitle.setSpacingAfter(6);
            doc.add(recentTitle);

            PdfPTable recTable = new PdfPTable(new float[]{1.4f, 0.9f, 2.5f, 1.2f, 1.2f});
            recTable.setWidthPercentage(100);
            for (String h : new String[]{"Date", "Session", "Subject", "Status", "Source"}) {
                recTable.addCell(createPdfHeaderCell(h));
            }
            for (Attendance a : recent) {
                Subject sub = subjectMap.get(a.getSubjectId());
                recTable.addCell(createPdfBodyCell(a.getDate().toString()));
                recTable.addCell(createPdfBodyCell("S" + a.getSessionNumber()));
                recTable.addCell(createPdfBodyCell(sub != null ? sub.getDisplayName() : "-"));
                recTable.addCell(createPdfBodyCell(a.getStatus().getDisplayName()));
                recTable.addCell(createPdfBodyCell(a.getSource() != null ? a.getSource().getDisplayName() : "MANUAL"));
            }
            doc.add(recTable);

            addPdfFooterNote(doc);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate student PDF report", e);
        }
    }

    public byte[] generateClassSummaryExcel(String classId, String subjectId, LocalDate startDate, LocalDate endDate) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new IllegalArgumentException("Class not found"));
        List<Student> students = studentRepository.findByClassIdAndActiveTrueOrderByRollNumberAsc(classId);
        List<Attendance> records = loadClassRecords(classId, subjectId, startDate, endDate);
        Set<LocalDate> holidays = holidayService.getAllHolidayDates();
        Map<String, List<Attendance>> byStudent = records.stream()
                .collect(Collectors.groupingBy(Attendance::getStudentId));

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Attendance Summary");
            CellStyle headerStyle = createExcelHeaderStyle(wb);
            CellStyle percentStyle = wb.createCellStyle();
            percentStyle.setDataFormat(wb.createDataFormat().getFormat("0.0%"));

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(appProperties.getInstitutionName() + " - " + classRoom.getDisplayName());

            Row headerRow = sheet.createRow(2);
            String[] cols = {"Roll Number", "Student Name", "Email", "Present", "Late", "Absent",
                    "Approved Leave Excl.", "Holidays Excl.", "Conducted", "Attendance %", "Standing"};
            for (int i = 0; i < cols.length; i++) {
                Cell c = headerRow.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            int rowNum = 3;
            for (Student s : students) {
                List<LeaveRequest> leaves = leaveRequestRepository.findByStudentIdAndStatus(s.getId(), LeaveStatus.APPROVED);
                AttendanceSummaryDto sum = calculationService.calculateForStudent(
                        byStudent.getOrDefault(s.getId(), List.of()), leaves, holidays);
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(s.getRollNumber());
                row.createCell(1).setCellValue(s.getFullName());
                row.createCell(2).setCellValue(s.getEmail());
                row.createCell(3).setCellValue(sum.getPresentCount());
                row.createCell(4).setCellValue(sum.getLateCount());
                row.createCell(5).setCellValue(sum.getAbsentCount());
                row.createCell(6).setCellValue(sum.getApprovedLeaveSessions());
                row.createCell(7).setCellValue(sum.getHolidaySessionsExcluded());
                row.createCell(8).setCellValue(sum.getConductedSessions());
                Cell pctCell = row.createCell(9);
                pctCell.setCellValue(sum.isHasConductedSessions() ? sum.getPercentage() / 100.0 : 0.0);
                pctCell.setCellStyle(percentStyle);
                row.createCell(10).setCellValue(!sum.isHasConductedSessions() ? "No Data"
                        : (sum.isLowAttendance() ? "Low Attendance" : "Satisfactory"));
            }

            for (int i = 0; i < cols.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate Excel summary", e);
        }
    }

    public byte[] generateDetailedRecordsExcel(String classId, String subjectId, LocalDate startDate, LocalDate endDate) {
        List<Attendance> records = loadClassRecords(classId, subjectId, startDate, endDate);
        Map<String, Student> studentMap = studentRepository.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, ClassRoom> classMap = classRoomRepository.findAll().stream()
                .collect(Collectors.toMap(ClassRoom::getId, Function.identity(), (a, b) -> a));
        Map<String, Subject> subjectMap = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity(), (a, b) -> a));

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Detailed Records");
            CellStyle headerStyle = createExcelHeaderStyle(wb);

            Row headerRow = sheet.createRow(0);
            String[] cols = {"Date", "Session", "Roll Number", "Student Name", "Class", "Subject", "Status", "Source", "Marked By", "Remarks"};
            for (int i = 0; i < cols.length; i++) {
                Cell c = headerRow.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (Attendance a : records) {
                Student st = studentMap.get(a.getStudentId());
                ClassRoom cl = classMap.get(a.getClassId());
                Subject sub = subjectMap.get(a.getSubjectId());

                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(a.getDate().toString());
                row.createCell(1).setCellValue(a.getSessionNumber());
                row.createCell(2).setCellValue(st != null ? st.getRollNumber() : "-");
                row.createCell(3).setCellValue(st != null ? st.getFullName() : "-");
                row.createCell(4).setCellValue(cl != null ? cl.getDisplayName() : "-");
                row.createCell(5).setCellValue(sub != null ? sub.getDisplayName() : "-");
                row.createCell(6).setCellValue(a.getStatus().getDisplayName());
                row.createCell(7).setCellValue(a.getSource() != null ? a.getSource().getDisplayName() : "MANUAL");
                row.createCell(8).setCellValue(a.getMarkedByUsername() != null ? a.getMarkedByUsername() : "-");
                row.createCell(9).setCellValue(a.getRemarks() != null ? a.getRemarks() : "");
            }

            for (int i = 0; i < cols.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate detailed Excel report", e);
        }
    }

    public byte[] generateStudentExcel(String studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        List<SubjectAttendanceSummaryDto> bySubject = attendanceService.getStudentSubjectSummaries(studentId);

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("My Attendance");
            CellStyle headerStyle = createExcelHeaderStyle(wb);
            CellStyle percentStyle = wb.createCellStyle();
            percentStyle.setDataFormat(wb.createDataFormat().getFormat("0.0%"));

            Row meta = sheet.createRow(0);
            meta.createCell(0).setCellValue("Student: " + student.getFullName() + " (" + student.getRollNumber() + ")");

            Row header = sheet.createRow(2);
            String[] cols = {"Subject Code", "Subject Name", "Present", "Late", "Absent", "Approved Leave Excl.", "Conducted", "Attendance %"};
            for (int i = 0; i < cols.length; i++) {
                Cell c = header.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            int r = 3;
            for (SubjectAttendanceSummaryDto dto : bySubject) {
                AttendanceSummaryDto s = dto.getSummary();
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(dto.getSubjectCode());
                row.createCell(1).setCellValue(dto.getSubjectName());
                row.createCell(2).setCellValue(s.getPresentCount());
                row.createCell(3).setCellValue(s.getLateCount());
                row.createCell(4).setCellValue(s.getAbsentCount());
                row.createCell(5).setCellValue(s.getApprovedLeaveSessions());
                row.createCell(6).setCellValue(s.getConductedSessions());
                Cell pct = row.createCell(7);
                pct.setCellValue(s.isHasConductedSessions() ? s.getPercentage() / 100.0 : 0.0);
                pct.setCellStyle(percentStyle);
            }
            for (int i = 0; i < cols.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate student Excel report", e);
        }
    }

    private List<Attendance> loadClassRecords(String classId, String subjectId, LocalDate startDate, LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : LocalDate.of(2020, 1, 1);
        LocalDate end = endDate != null ? endDate : LocalDate.of(2035, 12, 31);
        if (subjectId != null && !subjectId.isBlank()) {
            return attendanceRepository.findByClassIdAndSubjectIdAndDateBetweenOrderByDateAscSessionNumberAsc(
                    classId, subjectId, start, end);
        }
        return attendanceRepository.findByClassIdAndDateBetweenOrderByDateAsc(classId, start, end);
    }

    private void addPdfHeader(Document doc, String title, String subtitle) throws DocumentException {
        Font instFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(30, 58, 138));
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.BLACK);
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);

        Paragraph inst = new Paragraph(appProperties.getInstitutionName(), instFont);
        Paragraph t = new Paragraph(title, titleFont);
        Paragraph s = new Paragraph(subtitle + "   |   Generated: "
                + DateTimeUtil.formatInstant(Instant.now(), appProperties.getAttendance().getTimezone()), subFont);
        s.setSpacingAfter(8);
        doc.add(inst);
        doc.add(t);
        doc.add(s);
    }

    private void addPdfFooterNote(Document doc) throws DocumentException {
        Font noteFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Color.GRAY);
        Paragraph note = new Paragraph(
                "Calculation Rule: Attendance % = ((PRESENT + LATE) / Conducted Sessions) x 100. " +
                        "Institutional holidays and approved student leave sessions are excluded from conducted sessions.",
                noteFont);
        note.setSpacingBefore(14);
        doc.add(note);
    }

    private PdfPCell createPdfHeaderCell(String text) {
        Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(30, 64, 175));
        cell.setPadding(6);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        return cell;
    }

    private PdfPCell createPdfBodyCell(String text) {
        Font font = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-", font));
        cell.setPadding(5);
        return cell;
    }

    private CellStyle createExcelHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private String formatDateRangeSuffix(LocalDate start, LocalDate end) {
        if (start != null && end != null) {
            return " | Range: " + start + " to " + end;
        }
        if (start != null) {
            return " | From: " + start;
        }
        if (end != null) {
            return " | Until: " + end;
        }
        return "";
    }
}
