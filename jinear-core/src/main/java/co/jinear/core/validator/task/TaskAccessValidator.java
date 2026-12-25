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

    public boolean hasTaskAccess(String accountId, TaskDto taskDto) {
        return workspaceValidator.isAccountWorkspaceMember(accountId, taskDto.getWorkspaceId())
                && canSeeTaskAsProjectMember(accountId, taskDto);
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
