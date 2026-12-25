package co.jinear.core.validator.task;


import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskAccessValidator {

    private final TaskRetrieveService taskRetrieveService;
    private final TeamMemberRetrieveService teamMemberRetrieveService;
    private final TaskTeamVisibilityTypeAccessValidator taskTeamVisibilityTypeAccessValidator;
    private final WorkspaceValidator workspaceValidator;

    public void validateTaskAccess(String accountId, String taskId) {
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        validateTaskAccess(accountId, taskDto);
    }

    public void validateTaskAccess(String accountId, TaskDto taskDto) {
        workspaceValidator.validateHasAccess(accountId, taskDto.getWorkspaceId());
        TeamMemberDto teamMemberDto = retrieveTeamMembership(accountId, taskDto);
        taskTeamVisibilityTypeAccessValidator.validateTaskAccess(accountId, teamMemberDto, taskDto.getOwnerId(), taskDto.getAssignedTo());
    }

    public boolean hasTaskAccess(String accountId, TaskDto taskDto) {
        return workspaceValidator.isAccountWorkspaceMember(accountId, taskDto.getWorkspaceId())
                && canSeeTaskAsTeamMember(accountId, taskDto);
    }

    private boolean canSeeTaskAsTeamMember(String accountId, TaskDto taskDto) {
        return teamMemberRetrieveService.retrieveMembership(taskDto.getWorkspaceId(), taskDto.getTeamId(), accountId)
                .filter(teamMemberDto -> taskTeamVisibilityTypeAccessValidator.hasTaskAccess(accountId, teamMemberDto, taskDto.getOwnerId(), taskDto.getAssignedTo()))
                .isPresent();
    }

    private TeamMemberDto retrieveTeamMembership(String accountId, TaskDto taskDto) {
        return teamMemberRetrieveService.retrieveMembership(taskDto.getWorkspaceId(), taskDto.getTeamId(), accountId)
                .orElseThrow(NoAccessException::new);
    }
}
