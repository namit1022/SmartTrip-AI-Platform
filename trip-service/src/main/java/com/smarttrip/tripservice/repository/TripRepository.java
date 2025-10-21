package com.smarttrip.tripservice.repository;

import com.smarttrip.tripservice.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {
    List<Trip> findByUserId(Long userId);

    List<Trip> findByStartDateAfterAndStartDateBefore(LocalDate startDate, LocalDate endDate);
}