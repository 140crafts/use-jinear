package co.jinear.core.validator;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import co.jinear.core.validator.team.TeamAccessValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamAccessValidatorTest {

    private final WorkspaceMemberRetrieveService workspaceMemberRetrieveService = Mockito.mock(WorkspaceMemberRetrieveService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TeamAccessValidator teamAccessValidator = new TeamAccessValidator(workspaceMemberRetrieveService, teamMemberRetrieveService, Mockito.mock(TeamRetrieveService.class));

    @Test
    void aWorkspaceAdminOutsideTheTeamHasTeamAccessButIsNotATeamMember() {
        Mockito.when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional("workspace-admin", "ws-1")).thenReturn(Optional.of(WorkspaceAccountRoleType.ADMIN));
        Mockito.when(teamMemberRetrieveService.isAccountTeamMember("workspace-admin", "team-1")).thenReturn(false);

        assertThatCode(() -> teamAccessValidator.validateTeamAccess("workspace-admin", "ws-1", "team-1")).doesNotThrowAnyException();
        assertThatThrownBy(() -> teamAccessValidator.validateTeamMember("workspace-admin", "team-1")).isInstanceOf(NoAccessException.class);
    }

    @Test
    void aTeamMemberPassesTheTeamMemberCheck() {
        Mockito.when(teamMemberRetrieveService.isAccountTeamMember("team-member", "team-1")).thenReturn(true);

        assertThatCode(() -> teamAccessValidator.validateTeamMember("team-member", "team-1")).doesNotThrowAnyException();
    }
}
