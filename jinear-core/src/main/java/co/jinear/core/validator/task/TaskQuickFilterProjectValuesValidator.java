package co.jinear.core.validator.task;

import co.jinear.core.converter.task.quickfilter.TaskQuickFilterVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCustomFieldFilterVo;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskQuickFilterProjectValuesValidator {

    private static final String VALUE_NOT_IN_PROJECT_MESSAGE_KEY = "task.quick-filter.value-not-in-project";

    private final TopicRetrieveService topicRetrieveService;
    private final ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    private final TaskCustomFieldFilterValidator taskCustomFieldFilterValidator;
    private final TaskQuickFilterVoConverter taskQuickFilterVoConverter;

    public void validateValuesAreInProject(TaskQuickFilterCriteriaVo criteria, String workspaceId, String projectId, String currentAccountId) {
        validateTopics(criteria.getTopicIds(), projectId);
        validateWorkflowStatuses(criteria.getWorkflowStatusIds(), projectId);
        validateCustomFieldFilters(criteria.getCustomFieldFilters(), workspaceId, projectId, currentAccountId);
        validateAccountsAreProjectMembers(criteria, projectId);
    }

    private void validateTopics(List<String> topicIds, String projectId) {
        if (CollectionUtils.isEmpty(topicIds)) {
            return;
        }
        List<String> foundTopicIdsOfProject = topicRetrieveService.retrieveProjectTopics(projectId, topicIds)
                .stream()
                .map(TopicDto::getTopicId)
                .toList();
        validateAllAreInProject(topicIds, foundTopicIdsOfProject);
    }

    private void validateWorkflowStatuses(List<String> workflowStatusIds, String projectId) {
        if (CollectionUtils.isEmpty(workflowStatusIds)) {
            return;
        }
        List<String> workflowStatusIdsOfProject = projectWorkflowStatusRetrieveService.retrieveAll(projectId)
                .stream()
                .map(ProjectWorkflowStatusDto::getProjectWorkflowStatusId)
                .toList();
        validateAllAreInProject(workflowStatusIds, workflowStatusIdsOfProject);
    }

    private void validateCustomFieldFilters(List<TaskQuickFilterCustomFieldFilterVo> customFieldFilters, String workspaceId, String projectId, String currentAccountId) {
        if (CollectionUtils.isEmpty(customFieldFilters)) {
            return;
        }
        List<TaskCustomFieldFilterVo> filtersAsUsedByCurrentAccount = customFieldFilters.stream()
                .map(customFieldFilter -> taskQuickFilterVoConverter.mapToFilterAsUsedByAccount(customFieldFilter, currentAccountId))
                .toList();
        taskCustomFieldFilterValidator.validateFieldsAreAvailableAndFiltersMatchFieldTypes(filtersAsUsedByCurrentAccount, workspaceId, projectId);
        List<TaskCustomFieldDto> availableFields = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(workspaceId, projectId);
        customFieldFilters.forEach(customFieldFilter -> validateOptionsAreActiveOptionsOfField(customFieldFilter, availableFields));
    }

    private void validateOptionsAreActiveOptionsOfField(TaskQuickFilterCustomFieldFilterVo customFieldFilter, List<TaskCustomFieldDto> availableFields) {
        if (CollectionUtils.isEmpty(customFieldFilter.getOptionIds())) {
            return;
        }
        List<String> activeOptionIdsOfField = availableFields.stream()
                .filter(taskCustomFieldDto -> taskCustomFieldDto.getTaskCustomFieldId().equals(customFieldFilter.getTaskCustomFieldId()))
                .map(TaskCustomFieldDto::getActiveOptions)
                .flatMap(List::stream)
                .map(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId)
                .toList();
        validateAllAreInProject(customFieldFilter.getOptionIds(), activeOptionIdsOfField);
    }

    private void validateAccountsAreProjectMembers(TaskQuickFilterCriteriaVo criteria, String projectId) {
        Stream<List<String>> accountIdLists = Stream.of(criteria.getOwnerIds(), criteria.getAssigneeIds(), criteria.getCollaboratorIds());
        Stream<List<String>> accountIdListsOfCustomFieldFilters = Stream.ofNullable(criteria.getCustomFieldFilters())
                .flatMap(List::stream)
                .map(TaskQuickFilterCustomFieldFilterVo::getAccountIds);
        List<String> distinctAccountIds = Stream.concat(accountIdLists, accountIdListsOfCustomFieldFilters)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .distinct()
                .toList();
        if (!distinctAccountIds.isEmpty() && !projectMemberRetrieveService.isAllProjectMember(distinctAccountIds, projectId)) {
            throw new BusinessException(VALUE_NOT_IN_PROJECT_MESSAGE_KEY);
        }
    }

    private void validateAllAreInProject(List<String> givenIds, List<String> idsOfProject) {
        if (!idsOfProject.containsAll(givenIds)) {
            throw new BusinessException(VALUE_NOT_IN_PROJECT_MESSAGE_KEY);
        }
    }
}
