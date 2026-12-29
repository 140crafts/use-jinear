package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.enumtype.task.TaskQuickFilterValueType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class TaskQuickFilterValueTypeConverter implements AttributeConverter<TaskQuickFilterValueType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(TaskQuickFilterValueType type) {
        return Optional.ofNullable(type).map(TaskQuickFilterValueType::getValue).orElse(null);
    }

    @Override
    public TaskQuickFilterValueType convertToEntityAttribute(Integer value) {
        return Arrays.stream(TaskQuickFilterValueType.values())
                .filter(type -> Objects.equals(type.getValue(), value))
                .findFirst()
                .orElse(null);
    }
}
