package co.jinear.core.converter.task.customfield;

import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.model.entity.username.Username;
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
    @Mapping(source = "valuesInDisplayOrder", target = "values")
    TaskCustomFieldWithValuesDto mapFieldWithItsValues(TaskCustomField taskCustomField, List<TaskCustomFieldValue> valuesInDisplayOrder);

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
                .map(this::mapFieldWithItsValuesInDisplayOrder)
                .toList();
    }

    private TaskCustomFieldWithValuesDto mapFieldWithItsValuesInDisplayOrder(List<TaskCustomFieldValue> valuesOfOneFieldInCreationOrder) {
        TaskCustomField taskCustomField = fieldOfValues(valuesOfOneFieldInCreationOrder);
        List<TaskCustomFieldValue> valuesInDisplayOrder = valuesOfOneFieldInCreationOrder.stream()
                .sorted(valueDisplayOrder())
                .toList();
        return mapFieldWithItsValues(taskCustomField, valuesInDisplayOrder);
    }

    // A replace saves all values of a field in one request, often in the same millisecond, so the creation order cannot break a tie.
    private Comparator<TaskCustomFieldValue> valueDisplayOrder() {
        return Comparator.comparing(this::optionOrderOrNull, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(this::usernameOfAccountOrNull, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(TaskCustomFieldValue::getAccountId, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private Comparator<TaskCustomField> fieldDisplayOrder() {
        return Comparator.comparing(this::isProjectOwnField)
                .thenComparing(TaskCustomField::getOrder, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(TaskCustomField::getTaskCustomFieldId);
    }

    private TaskCustomField fieldOfValues(List<TaskCustomFieldValue> valuesOfOneField) {
        return valuesOfOneField.getFirst().getTaskCustomField();
    }

    private boolean isProjectOwnField(TaskCustomField taskCustomField) {
        return Objects.nonNull(taskCustomField.getProjectId());
    }

    private boolean isActiveFieldWithKnownType(TaskCustomField taskCustomField) {
        return Objects.isNull(taskCustomField.getPassiveId()) && Objects.nonNull(taskCustomField.getFieldType());
    }

    private String usernameOfAccountOrNull(TaskCustomFieldValue taskCustomFieldValue) {
        return Optional.ofNullable(taskCustomFieldValue.getAccount())
                .map(Account::getUsername)
                .map(Username::getUsername)
                .orElse(null);
    }

    private Integer optionOrderOrNull(TaskCustomFieldValue taskCustomFieldValue) {
        return Optional.ofNullable(taskCustomFieldValue.getOption())
                .map(TaskCustomFieldOption::getOrder)
                .orElse(null);
    }
}
