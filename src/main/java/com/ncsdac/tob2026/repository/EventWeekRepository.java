package com.ncsdac.tob2026.repository;

import com.ncsdac.tob2026.model.EventWeek;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EventWeekRepository extends JpaRepository<EventWeek, UUID> {
    Optional<EventWeek> findFirstByActiveTrueOrderByMondayDateDesc();
}