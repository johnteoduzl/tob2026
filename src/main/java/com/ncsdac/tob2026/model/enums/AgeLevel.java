package com.ncsdac.tob2026.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;

public enum AgeLevel {
    AGE_4_5("4-5"),
    AGE_6_7("6-7"),
    AGE_8("8"),
    AGE_9("9"),
    AGE_10("10"),
    AGE_11("11"),
    AGE_12("12"),
    AGE_13_14("13-14"),
    AGE_15_19("15-19");

    private final String label;

    AgeLevel(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    @JsonCreator
    public static AgeLevel fromLabel(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Age level cannot be null");
        }
        String trimmed = value.trim();
        return Arrays.stream(values())
                .filter(v -> v.label.equalsIgnoreCase(trimmed) || v.name().equalsIgnoreCase(trimmed))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid age level '" + value + "'. Allowed: 4-5, 6-7, 8, 9, 10, 11, 12, 13-14, 15-19"));
    }
}