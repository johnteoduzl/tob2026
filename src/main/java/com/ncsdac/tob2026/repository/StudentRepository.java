package com.ncsdac.tob2026.repository;

import com.ncsdac.tob2026.model.Student;
import com.ncsdac.tob2026.model.enums.AgeLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.UUID;
import java.util.List;

public interface StudentRepository extends JpaRepository<Student,UUID> {
    List<Student> findByAgeLevelInOrderByChildNameAsc(Collection<AgeLevel> ageLevels);
    boolean existsByChildNameIgnoreCaseAndParentContact(String childName, String parentContact);

    // T-Shirt aggregation across all registered students
    @Query("""
        SELECT s.ageLevel, s.tshirtSize, COUNT(s)
        FROM Student s
        GROUP BY s.ageLevel, s.tshirtSize
    """)
    List<Object[]> countTshirtsAllRegistered();

    // T-Shirt aggregation only for students who attended >= minDaysPresent in the given week
    @Query("""
        SELECT s.ageLevel, s.tshirtSize, COUNT(DISTINCT s.id)
        FROM Student s
        JOIN AttendanceRecord ar ON ar.student.id = s.id
        WHERE ar.week.id = :weekId
          AND ar.status = com.ncsdac.tob2026.model.enums.AttendanceStatus.PRESENT
        GROUP BY s.id, s.ageLevel, s.tshirtSize
        HAVING COUNT(ar.id) >= :minDaysPresent
    """)
    List<Object[]> findEligibleStudentsForTshirts(
            @Param("weekId") UUID weekId,
            @Param("minDaysPresent") long minDaysPresent);
}