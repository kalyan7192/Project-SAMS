package com.sams.service;

import com.sams.dto.TimetableForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.Timetable;
import com.sams.repository.TimetableRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimetableServiceTest {

    @Mock private TimetableRepository timetableRepository;
    @Mock private ActivityLogService activityLogService;

    private TimetableService service;

    @BeforeEach
    void setUp() {
        service = new TimetableService(timetableRepository, activityLogService);
    }

    @Test
    void rejectsEndTimeBeforeStartTime() {
        TimetableForm form = new TimetableForm();
        form.setClassId("c1"); form.setSubjectId("s1"); form.setTeacherId("t1");
        form.setDayOfWeek(DayOfWeek.MONDAY);
        form.setStartTime("11:00"); form.setEndTime("10:00");

        assertThrows(BusinessRuleException.class, () -> service.create(form));
    }

    @Test
    void rejectsOverlappingClassSlot() {
        Timetable existing = new Timetable();
        existing.setId("tt-1"); existing.setStartTime("09:00"); existing.setEndTime("10:00");
        when(timetableRepository.findByClassIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc("c1", DayOfWeek.MONDAY))
                .thenReturn(List.of(existing));

        TimetableForm form = new TimetableForm();
        form.setClassId("c1"); form.setSubjectId("s2"); form.setTeacherId("t2");
        form.setDayOfWeek(DayOfWeek.MONDAY);
        form.setStartTime("09:30"); form.setEndTime("10:30");

        assertThrows(DuplicateResourceException.class, () -> service.create(form));
    }

    @Test
    void rejectsTeacherScheduleConflict() {
        when(timetableRepository.findByClassIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc("c2", DayOfWeek.TUESDAY))
                .thenReturn(List.of());
        Timetable existingTeacherSlot = new Timetable();
        existingTeacherSlot.setId("tt-2"); existingTeacherSlot.setStartTime("10:00"); existingTeacherSlot.setEndTime("11:00");
        when(timetableRepository.findByTeacherIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc("t1", DayOfWeek.TUESDAY))
                .thenReturn(List.of(existingTeacherSlot));

        TimetableForm form = new TimetableForm();
        form.setClassId("c2"); form.setSubjectId("s1"); form.setTeacherId("t1");
        form.setDayOfWeek(DayOfWeek.TUESDAY);
        form.setStartTime("10:00"); form.setEndTime("11:00");

        assertThrows(DuplicateResourceException.class, () -> service.create(form));
    }
}
