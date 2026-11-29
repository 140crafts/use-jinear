package co.jinear.core.task;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskTeamVisibilityTypeAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskAccessValidatorTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String CALLER = "caller";

    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskAccessValidator taskAccessValidator = new TaskAccessValidator(
            Mockito.mock(TaskRetrieveService.class),
            teamMemberRetrieveService,
            new TaskTeamVisibilityTypeAccessValidator(),
            Mockito.mock(WorkspaceValidator.class));

    private TaskDto task(String ownerId, String assignedTo) {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId(WORKSPACE_ID);
        task.setTeamId(TEAM_ID);
        task.setOwnerId(ownerId);
        task.setAssignedTo(assignedTo);
        return task;
    }

    private void callerIsTeamMember(TeamMemberRoleType role, TeamTaskVisibilityType visibility) {
        TeamDto team = new TeamDto();
        team.setTeamId(TEAM_ID);
        team.setTaskVisibility(visibility);
        TeamMemberDto membership = new TeamMemberDto();
        membership.setAccountId(CALLER);
        membership.setTeamId(TEAM_ID);
        membership.setRole(role);
        membership.setTeam(team);
        Mockito.when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, CALLER)).thenReturn(Optional.of(membership));
    }

    @Test
    void aMemberOfATeamVisibleToAllMembersHasAccessToEveryTask() {
        callerIsTeamMember(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS);

        assertThatCode(() -> taskAccessValidator.validateTaskAccess(CALLER, task("owner", "assignee"))).doesNotThrowAnyException();
    }

    @Test
    void aMemberOfARestrictedTeamHasNoAccessToATaskOfSomeoneElse() {
        callerIsTeamMember(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatThrownBy(() -> taskAccessValidator.validateTaskAccess(CALLER, task("owner", "assignee"))).isInstanceOf(NoAccessException.class);
    }

    @Test
    void aMemberOfARestrictedTeamHasAccessToATaskTheyOwn() {
        callerIsTeamMember(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatCode(() -> taskAccessValidator.validateTaskAccess(CALLER, task(CALLER, "assignee"))).doesNotThrowAnyException();
    }

    @Test
    void aMemberOfARestrictedTeamHasAccessToATaskAssignedToThem() {
        callerIsTeamMember(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatCode(() -> taskAccessValidator.validateTaskAccess(CALLER, task("owner", CALLER))).doesNotThrowAnyException();
    }

    @Test
    void anAdminOfARestrictedTeamHasAccessToEveryTask() {
        callerIsTeamMember(TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatCode(() -> taskAccessValidator.validateTaskAccess(CALLER, task("owner", "assignee"))).doesNotThrowAnyException();
    }

    @Test
    void anAccountOutsideTheTeamHasNoAccess() {
        Mockito.when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, CALLER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskAccessValidator.validateTaskAccess(CALLER, task(CALLER, CALLER))).isInstanceOf(NoAccessException.class);
    }
}
