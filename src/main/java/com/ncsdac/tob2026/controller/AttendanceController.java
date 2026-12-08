package com.ncsdac.tob2026.controller;

import com.ncsdac.tob2026.dto.AttendanceDtos.*;
import com.ncsdac.tob2026.model.*;
import com.ncsdac.tob2026.model.enums.*;
import com.ncsdac.tob2026.repository.*;
import com.ncsdac.tob2026.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final EventWeekRepository weekRepository;
    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final AppUserRepository userRepository;

    @GetMapping("/active-week")
    public WeekDashboardResponse getActiveWeekDashboard(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String ageLevel) {

        EventWeek week = weekRepository.findFirstByActiveTrueOrderByMondayDateDesc()
                .orElseThrow(() -> new IllegalStateException("No active Monday-Friday week configured"));

        Set<AgeLevel> allowed = principal.getAllowedAgeLevels();
        if (allowed.isEmpty()) {
            return buildEmptyDashboard(week);
        }

        Collection<AgeLevel> queryLevels = allowed;
        if (ageLevel != null && !ageLevel.isBlank()) {
            AgeLevel requested = AgeLevel.fromLabel(ageLevel);
            if (!allowed.contains(requested)) {
                throw new AccessDeniedException("You do not have access to age level " + ageLevel);
            }
            queryLevels = List.of(requested);
        }

        List<Student> students = studentRepository.findByAgeLevelInOrderByChildNameAsc(queryLevels);
        List<AttendanceRecord> records = attendanceRepository.findByWeekIdAndStudentAgeLevels(week.getId(), queryLevels);

        Map<UUID, Map<DayOfWeekCode, AttendanceStatus>> statusByStudent = new HashMap<>();
        for (AttendanceRecord r : records) {
            statusByStudent
                    .computeIfAbsent(r.getStudent().getId(), k -> new EnumMap<>(DayOfWeekCode.class))
                    .put(r.getDayOfWeek(), r.getStatus());
        }

        List<StudentWeeklyRow> rows = students.stream().map(s -> {
            Map<DayOfWeekCode, AttendanceStatus> dayMap = new EnumMap<>(DayOfWeekCode.class);
            Map<DayOfWeekCode, AttendanceStatus> existing = statusByStudent.getOrDefault(s.getId(), Map.of());
            for (DayOfWeekCode day : DayOfWeekCode.values()) {
                dayMap.put(day, existing.getOrDefault(day, AttendanceStatus.ABSENT));
            }
            long presentCount = dayMap.values().stream().filter(st -> st == AttendanceStatus.PRESENT).count();

            return new StudentWeeklyRow(
                    s.getId(),
                    s.getChildName(),
                    s.getParentName(),
                    s.getParentContact(),
                    s.isMember(),
                    s.getChurchName(),
                    s.getAgeLevel().getLabel(),
                    s.getTshirtSize(),
                    dayMap,
                    presentCount
            );
        }).toList();

        Map<TshirtSize, Long> tshirtCounts = students.stream()
                .collect(Collectors.groupingBy(Student::getTshirtSize, Collectors.counting()));

        return new WeekDashboardResponse(
                week.getId(),
                week.getTitle(),
                week.getMondayDate(),
                deriveWeekDates(week.getMondayDate()),
                rows,
                tshirtCounts
        );
    }

    @PostMapping("/toggle")
    @Transactional
    @PreAuthorize("@ageAccessEvaluator.canAccessStudent(authentication, #request.studentId())")
    public Map<String, Object> toggleAttendance(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ToggleAttendanceRequest request) {

        EventWeek week = weekRepository.findById(request.weekId())
                .orElseThrow(() -> new IllegalArgumentException("Week not found"));
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        AppUser marker = userRepository.getReferenceById(principal.getUserId());

        AttendanceRecord record = attendanceRepository
                .findByWeekIdAndStudentIdAndDayOfWeek(week.getId(), student.getId(), request.dayOfWeek())
                .orElseGet(() -> AttendanceRecord.builder()
                        .week(week)
                        .student(student)
                        .dayOfWeek(request.dayOfWeek())
                        .build());

        record.setStatus(request.status());
        record.setMarkedBy(marker);
        record.setMarkedAt(Instant.now());
        attendanceRepository.save(record);

        return Map.of(
                "studentId", student.getId(),
                "dayOfWeek", request.dayOfWeek(),
                "status", request.status()
        );
    }

    private Map<DayOfWeekCode, LocalDate> deriveWeekDates(LocalDate monday) {
        Map<DayOfWeekCode, LocalDate> map = new EnumMap<>(DayOfWeekCode.class);
        map.put(DayOfWeekCode.MON, monday);
        map.put(DayOfWeekCode.TUE, monday.plusDays(1));
        map.put(DayOfWeekCode.WED, monday.plusDays(2));
        map.put(DayOfWeekCode.THUR, monday.plusDays(3));
        map.put(DayOfWeekCode.FRI, monday.plusDays(4));
        return map;
    }

    private WeekDashboardResponse buildEmptyDashboard(EventWeek week) {
        return new WeekDashboardResponse(
                week.getId(), week.getTitle(), week.getMondayDate(),
                deriveWeekDates(week.getMondayDate()), List.of(), Map.of());
    }
}