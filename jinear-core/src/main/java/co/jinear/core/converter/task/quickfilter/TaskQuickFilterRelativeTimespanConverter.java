package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class TaskQuickFilterRelativeTimespanConverter implements AttributeConverter<TaskQuickFilterRelativeTimespan, Integer> {

    @Override
    public Integer convertToDatabaseColumn(TaskQuickFilterRelativeTimespan type) {
        return Optional.ofNullable(type).map(TaskQuickFilterRelativeTimespan::getValue).orElse(null);
    }

    @Override
    public TaskQuickFilterRelativeTimespan convertToEntityAttribute(Integer value) {
        return Arrays.stream(TaskQuickFilterRelativeTimespan.values())
                .filter(type -> Objects.equals(type.getValue(), value))
                .findFirst()
                .orElse(null);
    }
}
