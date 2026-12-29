package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class TaskQuickFilterTypeConverter implements AttributeConverter<TaskQuickFilterType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(TaskQuickFilterType type) {
        return Optional.ofNullable(type).map(TaskQuickFilterType::getValue).orElse(null);
    }

    @Override
    public TaskQuickFilterType convertToEntityAttribute(Integer value) {
        return Arrays.stream(TaskQuickFilterType.values())
                .filter(type -> Objects.equals(type.getValue(), value))
                .findFirst()
                .orElse(null);
    }
}
