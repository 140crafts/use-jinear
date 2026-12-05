package co.jinear.core.converter.task.customfield;

import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class TaskCustomFieldTypeConverter implements AttributeConverter<TaskCustomFieldType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(TaskCustomFieldType type) {
        return Optional.ofNullable(type).map(TaskCustomFieldType::getValue).orElse(null);
    }

    @Override
    public TaskCustomFieldType convertToEntityAttribute(Integer value) {
        return Arrays.stream(TaskCustomFieldType.values())
                .filter(type -> Objects.equals(type.getValue(), value))
                .findFirst()
                .orElse(null);
    }
}
