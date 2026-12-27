package co.jinear.core.validator.task;


import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskAccessValidator {

    private final TaskRetrieveService taskRetrieveService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final TaskProjectVisibilityTypeAccessValidator taskProjectVisibilityTypeAccessValidator;
    private final WorkspaceValidator workspaceValidator;

    public void validateTaskAccess(String accountId, String taskId) {
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        validateTaskAccess(accountId, taskDto);
    }

    public void validateTaskAccess(String accountId, TaskDto taskDto) {
        workspaceValidator.validateHasAccess(accountId, taskDto.getWorkspaceId());
        ProjectMemberDto projectMemberDto = retrieveProjectMembership(accountId, taskDto);
        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(accountId, projectMemberDto, taskDto.getOwnerId(), taskDto.getAssignedTo());
    }

    public void validateAccessToEachTaskOfWorkspace(String accountId, String workspaceId, List<TaskDto> taskDtosOfWorkspace) {
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        List<String> projectIds = taskDtosOfWorkspace.stream()
                .map(TaskDto::getProjectId)
                .distinct()
                .toList();
        Map<String, ProjectMemberDto> projectMembershipByProjectId = projectMemberRetrieveService.retrieveMemberships(workspaceId, accountId, projectIds)
                .stream()
                .collect(Collectors.toMap(ProjectMemberDto::getProjectId, Function.identity()));
        taskDtosOfWorkspace.forEach(taskDto -> validateTaskAccess(accountId, projectMembershipByProjectId, taskDto));
    }

    public boolean hasTaskAccess(String accountId, TaskDto taskDto) {
        return workspaceValidator.isAccountWorkspaceMember(accountId, taskDto.getWorkspaceId())
                && canSeeTaskAsProjectMember(accountId, taskDto);
    }

    private void validateTaskAccess(String accountId, Map<String, ProjectMemberDto> projectMembershipByProjectId, TaskDto taskDto) {
        ProjectMemberDto projectMemberDto = Optional.ofNullable(projectMembershipByProjectId.get(taskDto.getProjectId()))
                .orElseThrow(NoAccessException::new);
        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(accountId, projectMemberDto, taskDto.getOwnerId(), taskDto.getAssignedTo());
    }

    private boolean canSeeTaskAsProjectMember(String accountId, TaskDto taskDto) {
        return projectMemberRetrieveService.retrieveMembership(taskDto.getWorkspaceId(), taskDto.getProjectId(), accountId)
                .filter(projectMemberDto -> taskProjectVisibilityTypeAccessValidator.hasTaskAccess(accountId, projectMemberDto, taskDto.getOwnerId(), taskDto.getAssignedTo()))
                .isPresent();
    }

    private ProjectMemberDto retrieveProjectMembership(String accountId, TaskDto taskDto) {
        return projectMemberRetrieveService.retrieveMembership(taskDto.getWorkspaceId(), taskDto.getProjectId(), accountId)
                .orElseThrow(NoAccessException::new);
    }
}
