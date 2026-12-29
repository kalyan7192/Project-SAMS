package com.sams.repository;

import com.sams.model.Timetable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface TimetableRepository extends MongoRepository<Timetable, String> {
    List<Timetable> findByActiveTrueOrderByDayOfWeekAscStartTimeAsc();
    List<Timetable> findByClassIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(String classId);
    List<Timetable> findByTeacherIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(String teacherId);
    List<Timetable> findByClassIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(String classId, DayOfWeek dayOfWeek);
    List<Timetable> findByTeacherIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(String teacherId, DayOfWeek dayOfWeek);
    List<Timetable> findByDayOfWeekAndActiveTrueOrderByStartTimeAsc(DayOfWeek dayOfWeek);
}
