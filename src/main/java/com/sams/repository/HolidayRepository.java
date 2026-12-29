package com.sams.repository;

import com.sams.model.Holiday;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HolidayRepository extends MongoRepository<Holiday, String> {
    Optional<Holiday> findByDate(LocalDate date);
    boolean existsByDate(LocalDate date);
    List<Holiday> findAllByOrderByDateAsc();
    List<Holiday> findByDateBetweenOrderByDateAsc(LocalDate startDate, LocalDate endDate);
}
