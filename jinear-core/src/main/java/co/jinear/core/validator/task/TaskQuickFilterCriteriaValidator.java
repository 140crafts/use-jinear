package co.jinear.core.validator.task;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskQuickFilterCriteriaValidator {

    private static final String CRITERIA_MISSING_MESSAGE_KEY = "task.quick-filter.criteria-missing";
    private static final String RELATIVE_TIMESPAN_OR_DATES_MESSAGE_KEY = "task.quick-filter.relative-timespan-or-dates";
    private static final String TIMESPAN_START_AFTER_END_MESSAGE_KEY = "task.quick-filter.timespan-start-after-end";

    private final TaskQuickFilterProjectValuesValidator taskQuickFilterProjectValuesValidator;

    public void validateCriteriaForProject(TaskQuickFilterCriteriaVo criteria, String workspaceId, String projectId, String currentAccountId) {
        validateHasAnyCriterion(criteria);
        validateTimespan(criteria);
        taskQuickFilterProjectValuesValidator.validateValuesAreInProject(criteria, workspaceId, projectId, currentAccountId);
    }

    private void validateHasAnyCriterion(TaskQuickFilterCriteriaVo criteria) {
        boolean hasAnyCriterion = hasAnyListedValue(criteria)
                || filtersByAccountThatUsesTheFilter(criteria)
                || hasRelativeTimespan(criteria)
                || hasTimespanDate(criteria);
        if (!hasAnyCriterion) {
            throw new BusinessException(CRITERIA_MISSING_MESSAGE_KEY);
        }
    }

    private void validateTimespan(TaskQuickFilterCriteriaVo criteria) {
        if (hasRelativeTimespan(criteria) && hasTimespanDate(criteria)) {
            throw new BusinessException(RELATIVE_TIMESPAN_OR_DATES_MESSAGE_KEY);
        }
        ZonedDateTime timespanStart = criteria.getTimespanStart();
        ZonedDateTime timespanEnd = criteria.getTimespanEnd();
        if (Objects.nonNull(timespanStart) && Objects.nonNull(timespanEnd) && timespanStart.isAfter(timespanEnd)) {
            throw new BusinessException(TIMESPAN_START_AFTER_END_MESSAGE_KEY);
        }
    }

    private boolean hasAnyListedValue(TaskQuickFilterCriteriaVo criteria) {
        return Stream.of(
                        criteria.getTopicIds(),
                        criteria.getOwnerIds(),
                        criteria.getAssigneeIds(),
                        criteria.getCollaboratorIds(),
                        criteria.getWorkflowStatusIds(),
                        criteria.getWorkflowStateGroups(),
                        criteria.getCustomFieldFilters())
                .anyMatch(values -> !CollectionUtils.isEmpty(values));
    }

    private boolean filtersByAccountThatUsesTheFilter(TaskQuickFilterCriteriaVo criteria) {
        return Boolean.TRUE.equals(criteria.getOwnersIncludeCurrentAccount())
                || Boolean.TRUE.equals(criteria.getAssigneesIncludeCurrentAccount())
                || Boolean.TRUE.equals(criteria.getCollaboratorsIncludeCurrentAccount());
    }

    private boolean hasRelativeTimespan(TaskQuickFilterCriteriaVo criteria) {
        return Objects.nonNull(criteria.getRelativeTimespan());
    }

    private boolean hasTimespanDate(TaskQuickFilterCriteriaVo criteria) {
        return Objects.nonNull(criteria.getTimespanStart()) || Objects.nonNull(criteria.getTimespanEnd());
    }
}
