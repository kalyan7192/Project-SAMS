package com.sams.service;

import com.sams.dto.TimetableForm;
import com.sams.exception.BusinessRuleException;
import com.sams.exception.DuplicateResourceException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.Timetable;
import com.sams.repository.TimetableRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.util.List;

@Service
public class TimetableService {

    private final TimetableRepository timetableRepository;
    private final ActivityLogService activityLogService;

    public TimetableService(TimetableRepository timetableRepository, ActivityLogService activityLogService) {
        this.timetableRepository = timetableRepository;
        this.activityLogService = activityLogService;
    }

    public List<Timetable> findAllActive() {
        return timetableRepository.findByActiveTrueOrderByDayOfWeekAscStartTimeAsc();
    }

    public List<Timetable> findForClass(String classId) {
        return timetableRepository.findByClassIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(classId);
    }

    public List<Timetable> findForTeacher(String teacherId) {
        return timetableRepository.findByTeacherIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(teacherId);
    }

    public List<Timetable> findForTeacherOnDay(String teacherId, DayOfWeek dayOfWeek) {
        return timetableRepository.findByTeacherIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(teacherId, dayOfWeek);
    }

    public List<Timetable> findForClassOnDay(String classId, DayOfWeek dayOfWeek) {
        return timetableRepository.findByClassIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(classId, dayOfWeek);
    }

    public Timetable getById(String id) {
        return timetableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found"));
    }

    public Timetable create(TimetableForm form) {
        validateTimeRangeAndConflicts(form, null);
        Timetable t = new Timetable();
        applyForm(t, form);
        Timetable saved = timetableRepository.save(t);
        activityLogService.log("TIMETABLE_CREATED", "TIMETABLE", saved.getId(),
                "Added timetable slot " + saved.getDayOfWeek() + " " + saved.getStartTime() + "-" + saved.getEndTime());
        return saved;
    }

    public Timetable update(String id, TimetableForm form) {
        Timetable t = getById(id);
        validateTimeRangeAndConflicts(form, id);
        applyForm(t, form);
        Timetable saved = timetableRepository.save(t);
        activityLogService.log("TIMETABLE_UPDATED", "TIMETABLE", saved.getId(),
                "Updated timetable slot " + saved.getDayOfWeek() + " " + saved.getStartTime() + "-" + saved.getEndTime());
        return saved;
    }

    public void delete(String id) {
        Timetable t = getById(id);
        timetableRepository.delete(t);
        activityLogService.log("TIMETABLE_DELETED", "TIMETABLE", id,
                "Deleted timetable slot " + t.getDayOfWeek() + " " + t.getStartTime() + "-" + t.getEndTime());
    }

    private void applyForm(Timetable t, TimetableForm form) {
        t.setClassId(form.getClassId());
        t.setSubjectId(form.getSubjectId());
        t.setTeacherId(form.getTeacherId());
        t.setDayOfWeek(form.getDayOfWeek());
        t.setStartTime(form.getStartTime().trim());
        t.setEndTime(form.getEndTime().trim());
        t.setRoom(form.getRoom() != null ? form.getRoom().trim() : null);
        t.setSessionNumber(form.getSessionNumber());
        t.setActive(form.isActive());
    }

    private void validateTimeRangeAndConflicts(TimetableForm form, String excludeId) {
        if (form.getStartTime().compareTo(form.getEndTime()) >= 0) {
            throw new BusinessRuleException("End time must be after start time.");
        }

        // Check overlapping slot for same class
        List<Timetable> classSlots = timetableRepository
                .findByClassIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(form.getClassId(), form.getDayOfWeek());
        for (Timetable slot : classSlots) {
            if (excludeId != null && excludeId.equals(slot.getId())) continue;
            if (overlaps(form.getStartTime(), form.getEndTime(), slot.getStartTime(), slot.getEndTime())) {
                throw new DuplicateResourceException("Class already has a scheduled lecture between "
                        + slot.getStartTime() + " and " + slot.getEndTime() + " on " + form.getDayOfWeek());
            }
        }

        // Check overlapping slot for same teacher
        List<Timetable> teacherSlots = timetableRepository
                .findByTeacherIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(form.getTeacherId(), form.getDayOfWeek());
        for (Timetable slot : teacherSlots) {
            if (excludeId != null && excludeId.equals(slot.getId())) continue;
            if (overlaps(form.getStartTime(), form.getEndTime(), slot.getStartTime(), slot.getEndTime())) {
                throw new DuplicateResourceException("Selected teacher already has a conflicting lecture between "
                        + slot.getStartTime() + " and " + slot.getEndTime() + " on " + form.getDayOfWeek());
            }
        }
    }

    private boolean overlaps(String start1, String end1, String start2, String end2) {
        return start1.compareTo(end2) < 0 && start2.compareTo(end1) < 0;
    }
}
