package com.ncsdac.tob2026.dto;

import com.ncsdac.tob2026.model.enums.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.*;

public class AttendanceDtos {

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {}

    public record LoginResponse(
            String token,
            UUID userId,
            String username,
            String fullName,
            Role role,
            List<String> allowedAgeLevels) {}

    public record StudentRequest(
            @NotBlank String childName,
            @NotBlank String parentName,
            @NotBlank String parentContact,
            boolean member,
            String churchName,
            @NotNull AgeLevel ageLevel,
            @NotNull TshirtSize tshirtSize) {}

    public record StudentWeeklyRow(
            UUID studentId,
            String childName,
            String parentName,
            String parentContact,
            boolean member,
            String churchName,
            String ageLevel,
            TshirtSize tshirtSize,
            Map<DayOfWeekCode, AttendanceStatus> days,
            long daysPresentCount) {}

    public record WeekDashboardResponse(
            UUID weekId,
            String title,
            LocalDate mondayDate,
            Map<DayOfWeekCode, LocalDate> dayDates,
            List<StudentWeeklyRow> students,
            Map<TshirtSize, Long> tshirtSummary) {}

    public record ToggleAttendanceRequest(
            @NotNull UUID weekId,
            @NotNull UUID studentId,
            @NotNull DayOfWeekCode dayOfWeek,
            @NotNull AttendanceStatus status) {}

    public record CreateUserRequest(
            @NotBlank String username,
            @NotBlank String password,
            @NotBlank String fullName,
            @NotNull Role role,
            Set<AgeLevel> allowedAgeLevels) {}

    public record UpdateUserMatrixRequest(
            @NotNull Set<AgeLevel> allowedAgeLevels,
            boolean active) {}

    public record UserMatrixRow(
            UUID userId,
            String username,
            String fullName,
            Role role,
            List<String> allowedAgeLevels,
            boolean active) {}

    public record CsvImportError(
            int rowNumber,
            String childName,
            String reason) {}

    public record CsvImportResult(
            int totalRowsRead,
            int importedCount,
            int skippedDuplicates,
            int failedCount,
            List<CsvImportError> errors) {}

    public record TshirtSummaryResponse(
            UUID weekId,
            String weekTitle,
            String filterMode, // "ALL_REGISTERED" or "ATTENDED_MIN_DAYS"
            int minDaysPresent,
            long totalShirtsNeeded,
            Map<TshirtSize, Long> totalsBySize,
            Map<String, Map<TshirtSize, Long>> breakdownByAgeLevel) {}
}