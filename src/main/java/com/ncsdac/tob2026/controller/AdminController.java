package com.ncsdac.tob2026.controller;

import com.ncsdac.tob2026.dto.AttendanceDtos.*;
import com.ncsdac.tob2026.model.*;
import com.ncsdac.tob2026.model.enums.AgeLevel;
import com.ncsdac.tob2026.model.enums.Role;
import com.ncsdac.tob2026.repository.*;
//import com.ncsdac.tob2026.service.StudentImportAndReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final StudentRepository studentRepository;
    private final AppUserRepository userRepository;
    private final EventWeekRepository weekRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.default-church-name}")
    private String defaultChurchName;

    // 1. Add New Member / Student
    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    public Student addStudent(@Valid @RequestBody StudentRequest request) {
        String resolvedChurch = (request.churchName() == null || request.churchName().isBlank())
                ? (request.member() ? defaultChurchName : "Visiting Church")
                : request.churchName().trim();

        Student student = Student.builder()
                .childName(request.childName().trim())
                .parentName(request.parentName().trim())
                .parentContact(request.parentContact().trim())
                .member(request.member())
                .churchName(resolvedChurch)
                .ageLevel(request.ageLevel())
                .tshirtSize(request.tshirtSize())
                .build();

        return studentRepository.save(student);
    }

    // 2. List All Users & Their Age-Level Access Matrix
    @GetMapping("/users")
    public List<UserMatrixRow> getAllUsersMatrix() {
        return userRepository.findAll().stream()
                .map(this::toMatrixRow)
                .toList();
    }

    // Create New Teacher / Admin Account (1 or More Age Groups for Teachers)
    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserMatrixRow createUser(@Valid @RequestBody CreateUserRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new IllegalArgumentException("Username already exists: " + request.username());
        }

        if (request.role() == Role.TEACHER) {
            if (request.allowedAgeLevels() == null || request.allowedAgeLevels().isEmpty()) {
                throw new IllegalArgumentException("Please assign at least one age group to a Teacher");
            }
        }

        AppUser user = AppUser.builder()
                .username(request.username().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .role(request.role())
                .active(true)
                .build();

        if (request.role() == Role.TEACHER) {
            user.setAllowedAgeLevels(request.allowedAgeLevels());
        }

        return toMatrixRow(userRepository.save(user));
    }

    // Update User's Assigned Age Groups in the Matrix (1 or More)
    @PutMapping("/users/{userId}/matrix")
    @Transactional
    public UserMatrixRow updateUserMatrix(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserMatrixRequest request) {

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() == Role.TEACHER) {
            if (request.allowedAgeLevels() == null || request.allowedAgeLevels().isEmpty()) {
                throw new IllegalArgumentException("Please select at least one age group");
            }
            user.setAllowedAgeLevels(request.allowedAgeLevels());
        }

        user.setActive(request.active());
        return toMatrixRow(userRepository.save(user));
    }
    // 5. Create & Activate a New Monday-Friday Event Week
    @PostMapping("/weeks")
    @Transactional
    public EventWeek createEventWeek(@RequestParam String title, @RequestParam LocalDate mondayDate) {
        if (mondayDate.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new IllegalArgumentException("Event week start date must be a Monday");
        }
        weekRepository.findAll().forEach(w -> w.setActive(false));
        EventWeek newWeek = EventWeek.builder()
                .title(title.trim())
                .mondayDate(mondayDate)
                .active(true)
                .build();
        return weekRepository.save(newWeek);
    }

    // Update Existing Student / Member (Admin Only)
    @PutMapping("/students/{studentId}")
    @Transactional
    public Student updateStudent(
            @PathVariable UUID studentId,
            @Valid @RequestBody StudentRequest request) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        String resolvedChurch = (request.churchName() == null || request.churchName().isBlank())
                ? (request.member() ? defaultChurchName : "Visiting Church")
                : request.churchName().trim();

        student.setChildName(request.childName().trim());
        student.setParentName(request.parentName().trim());
        student.setParentContact(request.parentContact().trim());
        student.setMember(request.member());
        student.setChurchName(resolvedChurch);
        student.setAgeLevel(request.ageLevel());
        student.setTshirtSize(request.tshirtSize());

        return studentRepository.save(student);
    }

    private UserMatrixRow toMatrixRow(AppUser user) {
        return new UserMatrixRow(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getAllowedAgeLevels().stream().map(AgeLevel::getLabel).toList(),
                user.isActive()
        );
    }
    

//    private final StudentImportAndReportService importAndReportService;
//
//    // 6. Bulk Import Students via CSV
//    @PostMapping(value = "/students/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    public CsvImportResult importStudentsCsv(
//            @RequestParam("file") MultipartFile file,
//            @RequestParam(defaultValue = "true") boolean skipDuplicates) throws IOException {
//        return importAndReportService.importStudentsFromCsv(file, skipDuplicates);
//    }
//
//    // 7. Download Blank/Sample CSV Import Template
//    @GetMapping(value = "/students/import-template", produces = "text/csv")
//    public ResponseEntity<byte[]> downloadImportTemplate() throws IOException {
//        byte[] csvBytes = importAndReportService.generateImportTemplateCsv()
//                .getBytes(StandardCharsets.UTF_8);
//
//        return ResponseEntity.ok()
//                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"students_import_template.csv\"")
//                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
//                .body(csvBytes);
//    }
//
//    // 8. T-Shirt Size Summary (JSON for Admin Dashboard Cards/Charts)
//    // Optional query params:
//    //   ?weekId=<uuid>         (defaults to active Mon-Fri week)
//    //   ?minDaysPresent=1      (omit or 0 for all registered; 1+ to count only kids who attended)
//    @GetMapping("/reports/tshirts")
//    public TshirtSummaryResponse getTshirtSummary(
//            @RequestParam(required = false) UUID weekId,
//            @RequestParam(required = false) Integer minDaysPresent) {
//        return importAndReportService.getTshirtSummary(weekId, minDaysPresent);
//    }
//
//    // 9. T-Shirt Size Summary Downloadable CSV Order Sheet
//    @GetMapping(value = "/reports/tshirts/export", produces = "text/csv")
//    public ResponseEntity<byte[]> exportTshirtSummaryCsv(
//            @RequestParam(required = false) UUID weekId,
//            @RequestParam(required = false) Integer minDaysPresent) throws IOException {
//
//        TshirtSummaryResponse summary = importAndReportService.getTshirtSummary(weekId, minDaysPresent);
//        byte[] csvBytes = importAndReportService.exportTshirtSummaryCsv(summary)
//                .getBytes(StandardCharsets.UTF_8);
//
//        return ResponseEntity.ok()
//                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tshirt_order_summary.csv\"")
//                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
//                .body(csvBytes);
//    }
}
