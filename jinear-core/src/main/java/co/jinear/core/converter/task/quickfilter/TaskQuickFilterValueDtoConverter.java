package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterCriteriaDto;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterCustomFieldFilterDto;
import co.jinear.core.model.entity.task.TaskQuickFilterValue;
import co.jinear.core.model.enumtype.task.TaskQuickFilterValueType;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface TaskQuickFilterValueDtoConverter {

    TaskQuickFilterCustomFieldFilterDto toCustomFieldFilter(TaskQuickFilterValue firstValue, List<TaskQuickFilterValue> valuesOfOneCustomField);

    void updateTimespan(@MappingTarget TaskQuickFilterCriteriaDto criteria, TaskQuickFilterValue timespanValue);

    default TaskQuickFilterCriteriaDto toCriteria(Set<TaskQuickFilterValue> activeValues) {
        List<TaskQuickFilterValue> topicValues = filterByType(activeValues, TaskQuickFilterValueType.TOPIC);
        List<TaskQuickFilterValue> ownerValues = filterByType(activeValues, TaskQuickFilterValueType.OWNER);
        List<TaskQuickFilterValue> assigneeValues = filterByType(activeValues, TaskQuickFilterValueType.ASSIGNEE);
        List<TaskQuickFilterValue> collaboratorValues = filterByType(activeValues, TaskQuickFilterValueType.COLLABORATOR);
        List<TaskQuickFilterValue> workflowStatusValues = filterByType(activeValues, TaskQuickFilterValueType.WORKFLOW_STATUS);
        List<TaskQuickFilterValue> workflowStateGroupValues = filterByType(activeValues, TaskQuickFilterValueType.WORKFLOW_STATE_GROUP);
        List<TaskQuickFilterValue> timespanValues = filterByType(activeValues, TaskQuickFilterValueType.TIMESPAN);
        List<TaskQuickFilterValue> customFieldValues = filterByType(activeValues, TaskQuickFilterValueType.CUSTOM_FIELD);
        TaskQuickFilterCriteriaDto criteria = new TaskQuickFilterCriteriaDto();
        criteria.setTopicIds(mapToNonNullList(topicValues, TaskQuickFilterValue::getTopicId));
        criteria.setOwnerIds(mapToNonNullList(ownerValues, TaskQuickFilterValue::getAccountId));
        criteria.setOwnersIncludeCurrentAccount(hasCurrentAccount(ownerValues));
        criteria.setAssigneeIds(mapToNonNullList(assigneeValues, TaskQuickFilterValue::getAccountId));
        criteria.setAssigneesIncludeCurrentAccount(hasCurrentAccount(assigneeValues));
        criteria.setCollaboratorIds(mapToNonNullList(collaboratorValues, TaskQuickFilterValue::getAccountId));
        criteria.setCollaboratorsIncludeCurrentAccount(hasCurrentAccount(collaboratorValues));
        criteria.setWorkflowStatusIds(mapToNonNullList(workflowStatusValues, TaskQuickFilterValue::getWorkflowStatusId));
        criteria.setWorkflowStateGroups(mapToNonNullList(workflowStateGroupValues, TaskQuickFilterValue::getWorkflowStateGroup));
        timespanValues.forEach(timespanValue -> updateTimespan(criteria, timespanValue));
        criteria.setCustomFieldFilters(toOneCustomFieldFilterPerField(customFieldValues));
        return criteria;
    }

    @AfterMapping
    default void mapValuesOfCustomField(@MappingTarget TaskQuickFilterCustomFieldFilterDto customFieldFilter, List<TaskQuickFilterValue> valuesOfOneCustomField) {
        customFieldFilter.setOptionIds(mapToNonNullList(valuesOfOneCustomField, TaskQuickFilterValue::getTaskCustomFieldOptionId));
        customFieldFilter.setAccountIds(mapToNonNullList(valuesOfOneCustomField, TaskQuickFilterValue::getAccountId));
        customFieldFilter.setAccountsIncludeCurrentAccount(hasCurrentAccount(valuesOfOneCustomField));
    }

    private List<TaskQuickFilterCustomFieldFilterDto> toOneCustomFieldFilterPerField(List<TaskQuickFilterValue> customFieldValues) {
        Map<String, List<TaskQuickFilterValue>> valuesByCustomFieldId = customFieldValues.stream()
                .collect(Collectors.groupingBy(TaskQuickFilterValue::getTaskCustomFieldId, LinkedHashMap::new, Collectors.toList()));
        return valuesByCustomFieldId.values()
                .stream()
                .map(this::toCustomFieldFilter)
                .toList();
    }

    private TaskQuickFilterCustomFieldFilterDto toCustomFieldFilter(List<TaskQuickFilterValue> valuesOfOneCustomField) {
        // The checkbox, number and date filters of a field are always in a single row.
        TaskQuickFilterValue firstValue = valuesOfOneCustomField.getFirst();
        return toCustomFieldFilter(firstValue, valuesOfOneCustomField);
    }

    private List<TaskQuickFilterValue> filterByType(Set<TaskQuickFilterValue> values, TaskQuickFilterValueType valueType) {
        return values.stream()
                .filter(value -> valueType.equals(value.getValueType()))
                .toList();
    }

    private <T> List<T> mapToNonNullList(List<TaskQuickFilterValue> values, Function<TaskQuickFilterValue, T> itemGetter) {
        return values.stream()
                .map(itemGetter)
                .filter(Objects::nonNull)
                .toList();
    }

    private Boolean hasCurrentAccount(List<TaskQuickFilterValue> values) {
        return values.stream()
                .map(TaskQuickFilterValue::getIsCurrentAccount)
                .anyMatch(Boolean.TRUE::equals);
    }
}
