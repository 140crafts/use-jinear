package co.jinear.core.converter.task.customfield;

import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {
                TaskCustomFieldDtoConverter.class,
                PlainAccountProfileDtoConverter.class
        })
public interface TaskCustomFieldValueDtoConverter {

    TaskCustomFieldValueDto map(TaskCustomFieldValue taskCustomFieldValue);

    @Mapping(source = "taskCustomField", target = "taskCustomField")
    @Mapping(source = "valuesInOptionOrder", target = "values")
    TaskCustomFieldWithValuesDto mapFieldWithItsValues(TaskCustomField taskCustomField, List<TaskCustomFieldValue> valuesInOptionOrder);

    default List<TaskCustomFieldWithValuesDto> groupActiveValuesByFieldInDisplayOrder(Set<TaskCustomFieldValue> activeValuesInCreationOrder) {
        return Optional.ofNullable(activeValuesInCreationOrder)
                .map(this::groupValuesOfActiveKnownTypeFieldsInDisplayOrder)
                .orElse(null);
    }

    private List<TaskCustomFieldWithValuesDto> groupValuesOfActiveKnownTypeFieldsInDisplayOrder(Set<TaskCustomFieldValue> activeValuesInCreationOrder) {
        Map<String, List<TaskCustomFieldValue>> valuesByFieldId = activeValuesInCreationOrder.stream()
                .filter(taskCustomFieldValue -> isActiveFieldWithKnownType(taskCustomFieldValue.getTaskCustomField()))
                .collect(Collectors.groupingBy(TaskCustomFieldValue::getTaskCustomFieldId, LinkedHashMap::new, Collectors.toList()));
        return valuesByFieldId.values().stream()
                .sorted(Comparator.comparing(this::fieldOfValues, fieldDisplayOrder()))
                .map(this::mapFieldWithItsValuesInOptionOrder)
                .toList();
    }

    private TaskCustomFieldWithValuesDto mapFieldWithItsValuesInOptionOrder(List<TaskCustomFieldValue> valuesOfOneFieldInCreationOrder) {
        TaskCustomField taskCustomField = fieldOfValues(valuesOfOneFieldInCreationOrder);
        List<TaskCustomFieldValue> valuesInOptionOrder = valuesOfOneFieldInCreationOrder.stream()
                .sorted(Comparator.comparing(this::optionOrderOrNull, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        return mapFieldWithItsValues(taskCustomField, valuesInOptionOrder);
    }

    private Comparator<TaskCustomField> fieldDisplayOrder() {
        return Comparator.comparing(this::isTeamOwnField)
                .thenComparing(TaskCustomField::getOrder, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(TaskCustomField::getTaskCustomFieldId);
    }

    private TaskCustomField fieldOfValues(List<TaskCustomFieldValue> valuesOfOneField) {
        return valuesOfOneField.getFirst().getTaskCustomField();
    }

    private boolean isTeamOwnField(TaskCustomField taskCustomField) {
        return Objects.nonNull(taskCustomField.getTeamId());
    }

    private boolean isActiveFieldWithKnownType(TaskCustomField taskCustomField) {
        return Objects.isNull(taskCustomField.getPassiveId()) && Objects.nonNull(taskCustomField.getFieldType());
    }

    private Integer optionOrderOrNull(TaskCustomFieldValue taskCustomFieldValue) {
        return Optional.ofNullable(taskCustomFieldValue.getOption())
                .map(TaskCustomFieldOption::getOrder)
                .orElse(null);
    }
}
