package co.jinear.core.manager.task;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityRetrieveService;
import co.jinear.core.validator.task.TaskProjectVisibilityTypeAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskRetrieveManager {

    private final WorkspaceRetrieveService workspaceRetrieveService;
    private final ProjectRetrieveService projectRetrieveService;
    private final WorkspaceValidator workspaceValidator;
    private final TaskRetrieveService taskRetrieveService;
    private final SessionInfoService sessionInfoService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final TaskProjectVisibilityTypeAccessValidator projectVisibilityTypeAccessValidator;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    private final WorkspaceActivityRetrieveService workspaceActivityRetrieveService;

    public TaskResponse retrieveWithWorkspaceNameAndProjectTagNo(String workspaceName,
                                                              String teamTag,
                                                              Integer tagNo) {
        String currentAccountId = sessionInfoService.currentAccountId();
        log.info("Retrieve task with workspace name and project tag no has started. workspaceName: {}, teamTag: {}, tagNo: {}, currentAccountId:{}", workspaceName, teamTag, tagNo, currentAccountId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithUsername(workspaceName);
        TeamDto teamDto = projectRetrieveService.retrieveProjectByTag(teamTag, workspaceDto.getWorkspaceId());
        TeamMemberDto teamMemberDto = validateAccess(currentAccountId, workspaceDto, teamDto.getTeamId());
        TaskDto taskDto = taskRetrieveService.retrieve(workspaceDto.getWorkspaceId(), teamDto.getTeamId(), tagNo);
        projectVisibilityTypeAccessValidator.validateTaskAccess(currentAccountId, teamMemberDto, taskDto.getOwnerId(), taskDto.getAssignedTo());
        return mapResponseWithClientNameAndRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    public TaskResponse retrieve(String taskId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        log.info("Retrieve task has started. taskId: {}, currentAccountId: {}", taskId, currentAccountId);
        TaskDto taskDto = taskRetrieveService.retrieve(taskId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(taskDto.getWorkspaceId());
        TeamMemberDto teamMemberDto = validateAccess(currentAccountId, workspaceDto, taskDto.getTeamId());
        projectVisibilityTypeAccessValidator.validateTaskAccess(currentAccountId, teamMemberDto, taskDto.getOwnerId(), taskDto.getAssignedTo());
        return mapResponseWithClientNameAndRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    private TeamMemberDto validateAccess(String currentAccountId, WorkspaceDto workspaceDto, String teamId) {
        workspaceValidator.validateHasAccess(currentAccountId, workspaceDto);
        return projectMemberRetrieveService.retrieveMembership(workspaceDto.getWorkspaceId(), teamId, currentAccountId)
                .orElseThrow(NoAccessException::new);
    }

    private TaskResponse mapResponseWithClientNameAndRelationsHiddenFromAccountMasked(String accountId, TaskDto taskDto) {
        TaskDto taskWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(accountId, taskDto);
        String taskId = taskWithHiddenRelationsMasked.getTaskId();
        workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(taskId)
                .ifPresent(taskWithHiddenRelationsMasked::setViaClientName);
        TaskResponse taskResponse = new TaskResponse();
        taskResponse.setTaskDto(taskWithHiddenRelationsMasked);
        return taskResponse;
    }
}
