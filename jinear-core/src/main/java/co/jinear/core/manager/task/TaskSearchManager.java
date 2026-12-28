package co.jinear.core.manager.task;

import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.response.task.TaskSearchResponse;
import co.jinear.core.model.vo.task.TaskFtsSearchVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskSearchService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskSearchManager {

    private final TaskSearchService taskSearchService;
    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    public TaskSearchResponse searchTask(TaskSearchRequest taskSearchRequest, int page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        List<ProjectMemberDto> projectMemberDtos = validateAccess(currentAccountId, taskSearchRequest);
        log.info("Search task has begun. accountId: {}", currentAccountId);
        Page<TaskDto> taskDtoPage = searchTasks(taskSearchRequest, projectMemberDtos, currentAccountId, page);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, projectMemberDtos, taskDtoPage);
    }

    private Page<TaskDto> searchTasks(TaskSearchRequest taskSearchRequest, List<ProjectMemberDto> projectMemberDtos, String currentAccountId, int page) {
        List<String> visibleToAllProjectIds = new ArrayList<>();
        List<String> ownerAndAssigneeProjectIds = new ArrayList<>();

        projectMemberDtos.forEach(projectMemberDto -> {
            ProjectDto projectDto = projectMemberDto.getProject();
            String projectId = projectDto.getProjectId();
            if (ProjectMemberRoleType.ADMIN.equals(projectMemberDto.getRole()) || ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS.equals(projectDto.getTaskVisibility())) {
                visibleToAllProjectIds.add(projectId);
            } else {
                ownerAndAssigneeProjectIds.add(projectId);
            }
        });

        TaskFtsSearchVo taskFtsSearchVo = mapVo(taskSearchRequest, visibleToAllProjectIds, ownerAndAssigneeProjectIds, currentAccountId, page);
        return taskSearchService.search(taskFtsSearchVo);
    }

    private List<ProjectMemberDto> validateAccess(String currentAccountId, TaskSearchRequest taskSearchRequest) {
        workspaceValidator.validateHasAccess(currentAccountId, taskSearchRequest.getWorkspaceId());
        validateProjectIdListHasNoBlankElement(taskSearchRequest);
        return retrieveMemberships(taskSearchRequest, currentAccountId);
    }

    private void validateProjectIdListHasNoBlankElement(TaskSearchRequest taskSearchRequest) {
        Optional.of(taskSearchRequest)
                .map(TaskSearchRequest::getProjectIdList)
                .map(Collection::stream)
                .filter(projectIdStream -> projectIdStream.anyMatch(StringUtils::isBlank))
                .ifPresent(projectIdStream -> {
                    throw new NotValidException();
                });
    }

    private List<ProjectMemberDto> retrieveMemberships(TaskSearchRequest taskSearchRequest, String currentAccount) {
        String workspaceId = taskSearchRequest.getWorkspaceId();
        return Optional.of(taskSearchRequest)
                .map(TaskSearchRequest::getProjectIdList)
                .filter(projectIds -> !projectIds.isEmpty())
                .map(projectIds -> projectMemberRetrieveService.retrieveMemberships(workspaceId, currentAccount, projectIds))
                .orElseGet(() -> projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(currentAccount, workspaceId));

    }

    private TaskFtsSearchVo mapVo(TaskSearchRequest taskSearchRequest, List<String> visibleToAllProjectIds, List<String> ownerAndAssigneeProjectIds, String currentAccountId, int page) {
        TaskFtsSearchVo taskFtsSearchVo = new TaskFtsSearchVo();
        taskFtsSearchVo.setQuery(taskSearchRequest.getQuery());
        taskFtsSearchVo.setWorkspaceId(taskSearchRequest.getWorkspaceId());
        taskFtsSearchVo.setVisibleToAllProjectIds(visibleToAllProjectIds);
        taskFtsSearchVo.setOwnerOrAssigneeProjectIds(ownerAndAssigneeProjectIds);
        taskFtsSearchVo.setAssignedTo(currentAccountId);
        taskFtsSearchVo.setOwnerId(currentAccountId);
        taskFtsSearchVo.setPage(page);
        return taskFtsSearchVo;
    }

    private TaskSearchResponse mapResponseWithRelationsHiddenFromAccountMasked(String accountId, List<ProjectMemberDto> projectMembershipsOfAccount, Page<TaskDto> taskDtoPage) {
        List<TaskDto> tasksWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(accountId, projectMembershipsOfAccount, taskDtoPage.getContent());
        Page<TaskDto> taskDtoPageWithHiddenRelationsMasked = new PageImpl<>(tasksWithHiddenRelationsMasked, taskDtoPage.getPageable(), taskDtoPage.getTotalElements());
        PageDto<TaskDto> data = new PageDto<>(taskDtoPageWithHiddenRelationsMasked);
        TaskSearchResponse response = new TaskSearchResponse();
        response.setResult(data);
        return response;
    }
}
