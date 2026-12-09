package com.ncsdac.tob2026.model.converter;

import com.ncsdac.tob2026.model.enums.AgeLevel;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class AgeLevelConverter implements AttributeConverter<AgeLevel, String> {

    @Override
    public String convertToDatabaseColumn(AgeLevel attribute) {
        return attribute == null ? null : attribute.getLabel();
    }

    @Override
    public AgeLevel convertToEntityAttribute(String dbData) {
        return dbData == null ? null : AgeLevel.fromLabel(dbData);
    }
}
