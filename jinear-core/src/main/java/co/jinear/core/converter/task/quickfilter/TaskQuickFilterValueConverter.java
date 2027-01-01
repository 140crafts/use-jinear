package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.entity.task.TaskQuickFilterValue;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import co.jinear.core.model.enumtype.task.TaskQuickFilterValueType;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCustomFieldFilterVo;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

@Component
public class TaskQuickFilterValueConverter {

    public List<TaskQuickFilterValue> convertToOneEntityPerValue(String taskQuickFilterId, TaskQuickFilterCriteriaVo criteria) {
        List<TaskQuickFilterValue> values = new ArrayList<>();
        values.addAll(toValues(TaskQuickFilterValueType.TOPIC, criteria.getTopicIds(), TaskQuickFilterValue::setTopicId));
        values.addAll(toAccountValues(TaskQuickFilterValueType.OWNER, criteria.getOwnerIds(), criteria.getOwnersIncludeCurrentAccount()));
        values.addAll(toAccountValues(TaskQuickFilterValueType.ASSIGNEE, criteria.getAssigneeIds(), criteria.getAssigneesIncludeCurrentAccount()));
        values.addAll(toAccountValues(TaskQuickFilterValueType.COLLABORATOR, criteria.getCollaboratorIds(), criteria.getCollaboratorsIncludeCurrentAccount()));
        values.addAll(toValues(TaskQuickFilterValueType.WORKFLOW_STATUS, criteria.getWorkflowStatusIds(), TaskQuickFilterValue::setWorkflowStatusId));
        values.addAll(convertStateGroupsToOneEntityPerStateGroup(criteria.getWorkflowStateGroups()));
        if (hasTimespan(criteria)) {
            values.add(toTimespanValue(criteria.getRelativeTimespan(), criteria.getTimespanStart(), criteria.getTimespanEnd()));
        }
        streamOf(criteria.getCustomFieldFilters())
                .map(this::toCustomFieldValues)
                .forEach(values::addAll);
        values.forEach(value -> value.setTaskQuickFilterId(taskQuickFilterId));
        return values;
    }

    public List<TaskQuickFilterValue> convertToOneEntityPerValue(String taskQuickFilterId, TaskQuickFilterType quickFilterType) {
        List<TaskQuickFilterValue> values = new ArrayList<>(convertStateGroupsToOneEntityPerStateGroup(quickFilterType.getWorkflowStateGroups()));
        if (Objects.nonNull(quickFilterType.getRelativeTimespan())) {
            values.add(toTimespanValue(quickFilterType.getRelativeTimespan(), null, null));
        }
        values.forEach(value -> value.setTaskQuickFilterId(taskQuickFilterId));
        return values;
    }

    private List<TaskQuickFilterValue> convertStateGroupsToOneEntityPerStateGroup(List<ProjectWorkflowStateGroup> workflowStateGroups) {
        return toValues(TaskQuickFilterValueType.WORKFLOW_STATE_GROUP, workflowStateGroups, TaskQuickFilterValue::setWorkflowStateGroup);
    }

    private boolean hasTimespan(TaskQuickFilterCriteriaVo criteria) {
        return Objects.nonNull(criteria.getRelativeTimespan())
                || Objects.nonNull(criteria.getTimespanStart())
                || Objects.nonNull(criteria.getTimespanEnd());
    }

    private TaskQuickFilterValue toTimespanValue(TaskQuickFilterRelativeTimespan relativeTimespan, ZonedDateTime timespanStart, ZonedDateTime timespanEnd) {
        TaskQuickFilterValue value = buildValue(TaskQuickFilterValueType.TIMESPAN);
        value.setRelativeTimespan(relativeTimespan);
        value.setTimespanStart(timespanStart);
        value.setTimespanEnd(timespanEnd);
        return value;
    }

    private List<TaskQuickFilterValue> toAccountValues(TaskQuickFilterValueType valueType, List<String> accountIds, Boolean includesCurrentAccount) {
        List<TaskQuickFilterValue> accountValues = toValues(valueType, accountIds, TaskQuickFilterValue::setAccountId);
        if (!Boolean.TRUE.equals(includesCurrentAccount)) {
            return accountValues;
        }
        TaskQuickFilterValue currentAccountValue = buildValue(valueType);
        currentAccountValue.setIsCurrentAccount(Boolean.TRUE);
        return Stream.concat(accountValues.stream(), Stream.of(currentAccountValue)).toList();
    }

    private List<TaskQuickFilterValue> toCustomFieldValues(TaskQuickFilterCustomFieldFilterVo customFieldFilter) {
        List<TaskQuickFilterValue> values = new ArrayList<>();
        values.addAll(toValues(TaskQuickFilterValueType.CUSTOM_FIELD, customFieldFilter.getOptionIds(), TaskQuickFilterValue::setTaskCustomFieldOptionId));
        values.addAll(toAccountValues(TaskQuickFilterValueType.CUSTOM_FIELD, customFieldFilter.getAccountIds(), customFieldFilter.getAccountsIncludeCurrentAccount()));
        if (hasCheckboxNumberOrDateFilter(customFieldFilter)) {
            values.add(toCheckboxNumberOrDateValue(customFieldFilter));
        }
        values.forEach(value -> value.setTaskCustomFieldId(customFieldFilter.getTaskCustomFieldId()));
        return values;
    }

    private boolean hasCheckboxNumberOrDateFilter(TaskQuickFilterCustomFieldFilterVo customFieldFilter) {
        return Stream.of(
                        Optional.ofNullable(customFieldFilter.getBooleanValue()),
                        Optional.ofNullable(customFieldFilter.getNumberFrom()),
                        Optional.ofNullable(customFieldFilter.getNumberTo()),
                        Optional.ofNullable(customFieldFilter.getDateFrom()),
                        Optional.ofNullable(customFieldFilter.getDateTo()))
                .anyMatch(Optional::isPresent);
    }

    private TaskQuickFilterValue toCheckboxNumberOrDateValue(TaskQuickFilterCustomFieldFilterVo customFieldFilter) {
        TaskQuickFilterValue value = buildValue(TaskQuickFilterValueType.CUSTOM_FIELD);
        value.setBooleanValue(customFieldFilter.getBooleanValue());
        value.setNumberFrom(customFieldFilter.getNumberFrom());
        value.setNumberTo(customFieldFilter.getNumberTo());
        value.setDateFrom(customFieldFilter.getDateFrom());
        value.setDateTo(customFieldFilter.getDateTo());
        return value;
    }

    private <T> List<TaskQuickFilterValue> toValues(TaskQuickFilterValueType valueType, List<T> items, BiConsumer<TaskQuickFilterValue, T> itemSetter) {
        return streamOf(items)
                .distinct()
                .map(item -> toValue(valueType, item, itemSetter))
                .toList();
    }

    private <T> TaskQuickFilterValue toValue(TaskQuickFilterValueType valueType, T item, BiConsumer<TaskQuickFilterValue, T> itemSetter) {
        TaskQuickFilterValue value = buildValue(valueType);
        itemSetter.accept(value, item);
        return value;
    }

    private TaskQuickFilterValue buildValue(TaskQuickFilterValueType valueType) {
        TaskQuickFilterValue value = new TaskQuickFilterValue();
        value.setValueType(valueType);
        return value;
    }

    private <T> Stream<T> streamOf(List<T> items) {
        return Optional.ofNullable(items)
                .orElseGet(List::of)
                .stream()
                .filter(Objects::nonNull);
    }
}
