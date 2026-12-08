package com.ncsdac.tob2026.service;
/*
import com.ncsdac.tob2026.dto.AttendanceDtos.*;
import com.ncsdac.tob2026.model.EventWeek;
import com.ncsdac.tob2026.model.Student;
import com.ncsdac.tob2026.model.enums.AgeLevel;
import com.ncsdac.tob2026.model.enums.TshirtSize;
import com.ncsdac.tob2026.repository.EventWeekRepository;
import com.ncsdac.tob2026.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
public class StudentImportAndReportService {

    private final StudentRepository studentRepository;
    private final EventWeekRepository weekRepository;

    @Value("${app.default-church-name}")
    private String defaultChurchName;

    /**
     * Expected CSV Headers (case-insensitive):
     * Child Name, Parents Name, Parents Contact Info, Member, Church Name, Age Level, Child Tshirt Size
     */

/******
    @Transactional
    public CsvImportResult importStudentsFromCsv(MultipartFile file, boolean skipDuplicates) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded CSV file is empty");
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .build();

        List<Student> validBatch = new ArrayList<>();
        List<CsvImportError> errors = new ArrayList<>();
        int totalRows = 0;
        int skippedDuplicates = 0;

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = new CSVParser(reader, format)) {

            for (CSVRecord record : parser) {
                totalRows++;
                int rowNum = (int) record.getRecordNumber() + 1; // +1 accounts for header row
                String childName = getCol(record, "Child Name", "child_name", "childName");

                try {
                    String parentName = requireCol(record, "Parents Name", "Parent Name", "parent_name");
                    String parentContact = requireCol(record, "Parents Contact Info", "Parent Contact", "parent_contact");
                    String memberRaw = requireCol(record, "Member", "is_member");
                    String churchRaw = getCol(record, "Church Name", "church_name");
                    String ageRaw = requireCol(record, "Age Level", "age_level");
                    String tshirtRaw = requireCol(record, "Child Tshirt Size", "Tshirt Size", "tshirt_size");

                    if (childName == null || childName.isBlank()) {
                        throw new IllegalArgumentException("Child Name is required");
                    }

                    boolean isMember = parseBooleanMember(memberRaw);
                    String resolvedChurch = (churchRaw == null || churchRaw.isBlank())
                            ? (isMember ? defaultChurchName : "Visiting Church")
                            : churchRaw.trim();

                    AgeLevel ageLevel = AgeLevel.fromLabel(ageRaw.trim());
                    TshirtSize tshirtSize = TshirtSize.valueOf(tshirtRaw.trim().toUpperCase());

                    if (skipDuplicates && studentRepository.existsByChildNameIgnoreCaseAndParentContact(
                            childName.trim(), parentContact.trim())) {
                        skippedDuplicates++;
                        continue;
                    }

                    validBatch.add(Student.builder()
                            .childName(childName.trim())
                            .parentName(parentName.trim())
                            .parentContact(parentContact.trim())
                            .member(isMember)
                            .churchName(resolvedChurch)
                            .ageLevel(ageLevel)
                            .tshirtSize(tshirtSize)
                            .build());

                } catch (Exception ex) {
                    errors.add(new CsvImportError(
                            rowNum,
                            (childName == null || childName.isBlank()) ? "<Missing Name>" : childName,
                            ex.getMessage()
                    ));
                }
            }
        }

        if (!validBatch.isEmpty()) {
            studentRepository.saveAll(validBatch);
        }

        return new CsvImportResult(
                totalRows,
                validBatch.size(),
                skippedDuplicates,
                errors.size(),
                errors
        );
    }

    public String generateImportTemplateCsv() throws IOException {
        StringWriter out = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("Child Name", "Parents Name", "Parents Contact Info",
                        "Member", "Church Name", "Age Level", "Child Tshirt Size")
                .build();

        try (CSVPrinter printer = new CSVPrinter(out, format)) {
            printer.printRecord("Liam Kamau", "Grace Kamau", "0712345678", "Yes", defaultChurchName, "6-9", "M");
            printer.printRecord("Amina Hassan", "Farid Hassan", "0722987654", "No", "Grace Chapel", "10-11", "L");
        }
        return out.toString();
    }

    @Transactional(readOnly = true)
    public TshirtSummaryResponse getTshirtSummary(UUID weekId, Integer minDaysPresent) {
        EventWeek week = (weekId != null)
                ? weekRepository.findById(weekId)
                .orElseThrow(() -> new IllegalArgumentException("Event week not found"))
                : weekRepository.findFirstByActiveTrueOrderByMondayDateDesc()
                .orElseThrow(() -> new IllegalStateException("No active Monday-Friday week found"));

        Map<TshirtSize, Long> totalsBySize = initSizeMap();
        Map<String, Map<TshirtSize, Long>> byAge = new LinkedHashMap<>();
        for (AgeLevel level : AgeLevel.values()) {
            byAge.put(level.getLabel(), initSizeMap());
        }

        long grandTotal = 0;
        boolean filterByAttendance = (minDaysPresent != null && minDaysPresent > 0);

        if (!filterByAttendance) {
            for (Object[] row : studentRepository.countTshirtsAllRegistered()) {
                AgeLevel age = (AgeLevel) row[0];
                TshirtSize size = (TshirtSize) row[1];
                long count = (Long) row[2];

                totalsBySize.merge(size, count, Long::sum);
                byAge.get(age.getLabel()).merge(size, count, Long::sum);
                grandTotal += count;
            }
        } else {
            for (Object[] row : studentRepository.findEligibleStudentsForTshirts(week.getId(), minDaysPresent)) {
                AgeLevel age = (AgeLevel) row[0];
                TshirtSize size = (TshirtSize) row[1];

                totalsBySize.merge(size, 1L, Long::sum);
                byAge.get(age.getLabel()).merge(size, 1L, Long::sum);
                grandTotal += 1;
            }
        }

        return new TshirtSummaryResponse(
                week.getId(),
                week.getTitle(),
                filterByAttendance ? "ATTENDED_MIN_DAYS" : "ALL_REGISTERED",
                filterByAttendance ? minDaysPresent : 0,
                grandTotal,
                totalsBySize,
                byAge
        );
    }

    public String exportTshirtSummaryCsv(TshirtSummaryResponse summary) throws IOException {
        StringWriter out = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("Age Level", "S", "M", "L", "XL", "XXL", "XXXL", "Row Total")
                .build();

        try (CSVPrinter printer = new CSVPrinter(out, format)) {
            for (Map.Entry<String, Map<TshirtSize, Long>> entry : summary.breakdownByAgeLevel().entrySet()) {
                Map<TshirtSize, Long> counts = entry.getValue();
                long rowTotal = counts.values().stream().mapToLong(Long::longValue).sum();
                printer.printRecord(
                        entry.getKey(),
                        counts.get(TshirtSize.S),
                        counts.get(TshirtSize.M),
                        counts.get(TshirtSize.L),
                        counts.get(TshirtSize.XL),
                        counts.get(TshirtSize.XXL),
                        counts.get(TshirtSize.XXXL),
                        rowTotal
                );
            }
            Map<TshirtSize, Long> totals = summary.totalsBySize();
            printer.printRecord(
                    "TOTAL",
                    totals.get(TshirtSize.S),
                    totals.get(TshirtSize.M),
                    totals.get(TshirtSize.L),
                    totals.get(TshirtSize.XL),
                    totals.get(TshirtSize.XXL),
                    totals.get(TshirtSize.XXXL),
                    summary.totalShirtsNeeded()
            );
        }
        return out.toString();
    }

    private Map<TshirtSize, Long> initSizeMap() {
        Map<TshirtSize, Long> map = new EnumMap<>(TshirtSize.class);
        for (TshirtSize size : TshirtSize.values()) {
            map.put(size, 0L);
        }
        return map;
    }

    private String getCol(CSVRecord record, String... aliases) {
        for (String alias : aliases) {
            if (record.isMapped(alias)) {
                return record.get(alias);
            }
        }
        return null;
    }

    private String requireCol(CSVRecord record, String... aliases) {
        String val = getCol(record, aliases);
        if (val == null || val.isBlank()) {
            throw new IllegalArgumentException("Missing required column: " + aliases[0]);
        }
        return val;
    }

    private boolean parseBooleanMember(String raw) {
        String norm = raw.trim().toLowerCase();
        return switch (norm) {
            case "yes", "y", "true", "1" -> true;
            case "no", "n", "false", "0" -> false;
            default -> throw new IllegalArgumentException("Invalid Member value '" + raw + "' (expected Yes/No)");
        };
    }



} ****/