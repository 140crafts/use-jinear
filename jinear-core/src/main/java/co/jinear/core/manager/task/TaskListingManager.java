package co.jinear.core.manager.task;

import co.jinear.core.converter.task.TaskFilterRequestConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.response.task.TaskListingListedResponse;
import co.jinear.core.model.response.task.TaskListingPaginatedResponse;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.validator.task.TaskCustomFieldFilterValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskListingManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final TaskListingService taskListingService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final TaskFilterRequestConverter taskFilterRequestConverter;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    private final TaskCustomFieldFilterValidator taskCustomFieldFilterValidator;

    public TaskListingPaginatedResponse filterTasks(TaskFilterRequest taskFilterRequest) {
        String currentAccount = sessionInfoService.currentAccountId();
        validateTaskBoardOrder(taskFilterRequest);
        validateProjectIdListHasNoBlankElement(taskFilterRequest);
        validateWorkspaceAccess(currentAccount, taskFilterRequest.getWorkspaceId());
        List<ProjectMemberDto> memberships = retrieveMemberships(taskFilterRequest, currentAccount);
        validateAccountMembershipsInRequestedProjects(taskFilterRequest, memberships);
        validateProjectTaskVisibilityAndMemberRoleForAll(memberships);

        TaskSearchFilterVo taskSearchFilterVo = taskFilterRequestConverter.convert(taskFilterRequest, memberships);
        validateCustomFieldFilters(taskFilterRequest, taskSearchFilterVo);
        Page<TaskDto> taskDtoPage = taskListingService.filterTasks(taskSearchFilterVo);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccount, memberships, taskDtoPage);
    }

    private void validateCustomFieldFilters(TaskFilterRequest taskFilterRequest, TaskSearchFilterVo taskSearchFilterVo) {
        String onlyRequestedProjectIdOrNull = Optional.of(taskFilterRequest)
                .map(TaskFilterRequest::getProjectIdList)
                .filter(projectIds -> projectIds.size() == 1)
                .map(List::getFirst)
                .orElse(null);
        List<TaskCustomFieldFilterVo> customFieldFilters = taskSearchFilterVo.getCustomFieldFilters();
        taskCustomFieldFilterValidator.validateFieldsAreAvailableAndFiltersMatchFieldTypes(customFieldFilters, taskFilterRequest.getWorkspaceId(), onlyRequestedProjectIdOrNull);
    }

    private void validateTaskBoardOrder(TaskFilterRequest taskFilterRequest) {
        if (FilterSort.TASK_BOARD_ORDER.equals(taskFilterRequest.getSort()) && (CollectionUtils.isEmpty(taskFilterRequest.getTaskboardIds()) || taskFilterRequest.getTaskboardIds().size() != 1)) {
            throw new NotValidException("task.filter.task-board-order-single-board");
        }
    }

    private List<ProjectMemberDto> retrieveMemberships(TaskFilterRequest taskFilterRequest, String currentAccount) {
        String workspaceId = taskFilterRequest.getWorkspaceId();
        return Optional.of(taskFilterRequest)
                .map(TaskFilterRequest::getProjectIdList)
                .filter(projectIds -> !projectIds.isEmpty())
                .map(projectIds -> projectMemberRetrieveService.retrieveMemberships(workspaceId, currentAccount, projectIds))
                .orElseGet(() -> projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(currentAccount, workspaceId));
    }

    private void validateWorkspaceAccess(String accountId, String workspaceId) {
        workspaceValidator.validateHasAccess(accountId, workspaceId);
    }

    private void validateProjectTaskVisibilityAndMemberRoleForAll(List<ProjectMemberDto> memberships) {
        memberships.forEach(this::validateProjectTaskVisibilityAndMemberRole);
    }

    private void validateProjectTaskVisibilityAndMemberRole(ProjectMemberDto projectMemberDto) {
        ProjectDto projectDto = projectMemberDto.getProject();
        ProjectMemberRoleType role = projectMemberDto.getRole();

        if (OWNER_ASSIGNEE_AND_ADMINS.equals(projectDto.getTaskVisibility()) && !List.of(ProjectMemberRoleType.ADMIN, ProjectMemberRoleType.MEMBER).contains(role)) {
            throw new NoAccessException();
        }
    }

    private void validateAccountMembershipsInRequestedProjects(TaskFilterRequest taskFilterRequest, List<ProjectMemberDto> memberships) {
        List<String> projectIdList = taskFilterRequest.getProjectIdList();
        if (Objects.nonNull(projectIdList)) {
            List<String> membershipProjectIds = memberships.stream().map(ProjectMemberDto::getProjectId).toList();
            if (projectIdList.size() > membershipProjectIds.size()) {
                throw new NoAccessException();
            }
            projectIdList.forEach(projectId -> {
                if (!membershipProjectIds.contains(projectId)) {
                    throw new NoAccessException();
                }
            });
        }
    }

    private void validateProjectIdListHasNoBlankElement(TaskFilterRequest taskFilterRequest) {
        Optional.of(taskFilterRequest)
                .map(TaskFilterRequest::getProjectIdList)
                .map(Collection::stream)
                .filter(projectIdStream -> projectIdStream.anyMatch(StringUtils::isBlank))
                .ifPresent(projectIdStream -> {
                    throw new NotValidException();
                });
    }

    private TaskListingPaginatedResponse mapResponseWithRelationsHiddenFromAccountMasked(String accountId, List<ProjectMemberDto> projectMembershipsOfAccount, Page<TaskDto> taskDtoPage) {
        List<TaskDto> tasksWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(accountId, projectMembershipsOfAccount, taskDtoPage.getContent());
        Page<TaskDto> taskDtoPageWithHiddenRelationsMasked = new PageImpl<>(tasksWithHiddenRelationsMasked, taskDtoPage.getPageable(), taskDtoPage.getTotalElements());
        TaskListingPaginatedResponse taskListingPaginatedResponse = new TaskListingPaginatedResponse();
        taskListingPaginatedResponse.setTaskDtoPage(new PageDto<>(taskDtoPageWithHiddenRelationsMasked));
        return taskListingPaginatedResponse;
    }

    private TaskListingListedResponse mapResponse(List<TaskDto> allTasks) {
        TaskListingListedResponse taskListingListedResponse = new TaskListingListedResponse();
        taskListingListedResponse.setTaskDtoList(allTasks);
        return taskListingListedResponse;
    }
}
