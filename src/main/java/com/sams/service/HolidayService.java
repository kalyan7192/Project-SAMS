package com.sams.service;

import com.sams.dto.HolidayForm;
import com.sams.exception.DuplicateResourceException;
import com.sams.exception.ResourceNotFoundException;
import com.sams.model.Holiday;
import com.sams.repository.HolidayRepository;
import com.sams.security.SecurityUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HolidayService {

    private final HolidayRepository holidayRepository;
    private final ActivityLogService activityLogService;

    public HolidayService(HolidayRepository holidayRepository, ActivityLogService activityLogService) {
        this.holidayRepository = holidayRepository;
        this.activityLogService = activityLogService;
    }

    public List<Holiday> findAll() {
        return holidayRepository.findAllByOrderByDateAsc();
    }

    public List<Holiday> findBetween(LocalDate start, LocalDate end) {
        return holidayRepository.findByDateBetweenOrderByDateAsc(start, end);
    }

    public Set<LocalDate> getAllHolidayDates() {
        return holidayRepository.findAll().stream()
                .map(Holiday::getDate)
                .collect(Collectors.toSet());
    }

    public boolean isHoliday(LocalDate date) {
        return date != null && holidayRepository.existsByDate(date);
    }

    public Holiday getByDate(LocalDate date) {
        return holidayRepository.findByDate(date).orElse(null);
    }

    public Holiday getById(String id) {
        return holidayRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Holiday not found"));
    }

    public Holiday create(HolidayForm form) {
        if (holidayRepository.existsByDate(form.getDate())) {
            throw new DuplicateResourceException("A holiday already exists on " + form.getDate());
        }
        Holiday holiday = new Holiday();
        holiday.setDate(form.getDate());
        holiday.setName(form.getName().trim());
        holiday.setDescription(form.getDescription() != null ? form.getDescription().trim() : null);
        holiday.setType(form.getType().trim());
        holiday.setCreatedByUsername(SecurityUtils.getCurrentUsername());
        Holiday saved = holidayRepository.save(holiday);
        activityLogService.log("HOLIDAY_CREATED", "HOLIDAY", saved.getId(),
                "Added holiday '" + saved.getName() + "' on " + saved.getDate());
        return saved;
    }

    public Holiday update(String id, HolidayForm form) {
        Holiday holiday = getById(id);
        if (!holiday.getDate().equals(form.getDate()) && holidayRepository.existsByDate(form.getDate())) {
            throw new DuplicateResourceException("Another holiday already exists on " + form.getDate());
        }
        holiday.setDate(form.getDate());
        holiday.setName(form.getName().trim());
        holiday.setDescription(form.getDescription() != null ? form.getDescription().trim() : null);
        holiday.setType(form.getType().trim());
        Holiday saved = holidayRepository.save(holiday);
        activityLogService.log("HOLIDAY_UPDATED", "HOLIDAY", saved.getId(),
                "Updated holiday '" + saved.getName() + "' (" + saved.getDate() + ")");
        return saved;
    }

    public void delete(String id) {
        Holiday holiday = getById(id);
        holidayRepository.delete(holiday);
        activityLogService.log("HOLIDAY_DELETED", "HOLIDAY", id,
                "Deleted holiday '" + holiday.getName() + "' (" + holiday.getDate() + ")");
    }
}
