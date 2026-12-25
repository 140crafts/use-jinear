package co.jinear.core.converter.icon;

import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class AppIconEnumTypeConverter implements AttributeConverter<AppIconEnumType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(AppIconEnumType appIconEnumType) {
        return Optional.ofNullable(appIconEnumType).map(AppIconEnumType::getValue).orElse(null);
    }

    @Override
    public AppIconEnumType convertToEntityAttribute(Integer databaseValue) {
        return Arrays.stream(AppIconEnumType.values())
                .filter(appIconEnumType -> Objects.equals(appIconEnumType.getValue(), databaseValue))
                .findFirst()
                .orElse(null);
    }
}
