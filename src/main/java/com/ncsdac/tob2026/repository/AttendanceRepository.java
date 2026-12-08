
package com.ncsdac.tob2026.repository;

import com.ncsdac.tob2026.model.AttendanceRecord;
import com.ncsdac.tob2026.model.enums.AgeLevel;
import com.ncsdac.tob2026.model.enums.DayOfWeekCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, UUID> {

    Optional<AttendanceRecord> findByWeekIdAndStudentIdAndDayOfWeek(
            UUID weekId, UUID studentId, DayOfWeekCode dayOfWeek);

    @Query("""
        SELECT ar FROM AttendanceRecord ar
        JOIN FETCH ar.student s
        WHERE ar.week.id = :weekId
          AND s.ageLevel IN :ageLevels
    """)
    List<AttendanceRecord> findByWeekIdAndStudentAgeLevels(
            @Param("weekId") UUID weekId,
            @Param("ageLevels") Collection<AgeLevel> ageLevels);
}