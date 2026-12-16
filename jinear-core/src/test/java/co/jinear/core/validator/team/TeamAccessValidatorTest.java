package co.jinear.core.validator.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamAccessValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "ws-1";
    private static final String TEAM_ID = "team-1";

    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private TeamRetrieveService teamRetrieveService;

    private TeamAccessValidator teamAccessValidator;

    @BeforeEach
    void setUp() {
        teamAccessValidator = new TeamAccessValidator(workspaceMemberRetrieveService, teamMemberRetrieveService, teamRetrieveService);
    }

    @Test
    void should_give_team_access_but_not_team_membership_to_workspace_admin_outside_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.ADMIN));
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        teamAccessValidator.validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> teamAccessValidator.validateTeamMember(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_pass_team_member_check_for_team_member() {
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        teamAccessValidator.validateTeamMember(ACCOUNT_ID, TEAM_ID);
    }

    @Test
    void should_give_team_access_to_workspace_owner_without_membership_lookup() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.OWNER));

        teamAccessValidator.validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        verifyNoInteractions(teamMemberRetrieveService);
    }

    @Test
    void should_give_team_access_to_workspace_member_in_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        teamAccessValidator.validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);
    }

    @Test
    void should_refuse_team_access_to_workspace_member_outside_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> teamAccessValidator.validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_refuse_team_access_to_account_outside_the_workspace() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> teamAccessValidator.validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_team_access_in_workspace_of_retrieved_team() {
        TeamDto teamDto = buildTeam();
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> teamAccessValidator.validateTeamAccess(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_team_access_in_workspace_of_given_team() {
        TeamDto teamDto = buildTeam();
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.ADMIN));

        teamAccessValidator.validateTeamAccess(ACCOUNT_ID, teamDto);

        verifyNoInteractions(teamRetrieveService);
    }

    @Test
    void should_pass_when_all_accounts_are_team_members() {
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(teamMemberRetrieveService.isAllTeamMember(accountIds, TEAM_ID)).thenReturn(true);

        teamAccessValidator.validateAllHasTeamAccess(accountIds, TEAM_ID);
    }

    @Test
    void should_throw_exception_when_any_account_is_not_team_member() {
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(teamMemberRetrieveService.isAllTeamMember(accountIds, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> teamAccessValidator.validateAllHasTeamAccess(accountIds, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_return_team_access_for_team_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        boolean teamAccess = teamAccessValidator.checkTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAccess).isTrue();
    }

    @Test
    void should_return_no_team_access_for_member_outside_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        boolean teamAccess = teamAccessValidator.checkTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAccess).isFalse();
    }

    @Test
    void should_return_team_admin_access_for_team_admin() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountHasRoleInTeam(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN)).thenReturn(true);

        boolean teamAdminAccess = teamAccessValidator.checkTeamAdminAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAdminAccess).isTrue();
    }

    @Test
    void should_return_team_admin_access_for_workspace_owner() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.OWNER));

        boolean teamAdminAccess = teamAccessValidator.checkTeamAdminAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAdminAccess).isTrue();
        verifyNoInteractions(teamMemberRetrieveService);
    }

    @Test
    void should_return_no_team_admin_access_for_team_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountHasRoleInTeam(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN)).thenReturn(false);

        boolean teamAdminAccess = teamAccessValidator.checkTeamAdminAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAdminAccess).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceAccountRoleType.class, names = {"OWNER", "ADMIN"})
    void should_give_team_admin_access_to_workspace_owner_or_admin(WorkspaceAccountRoleType workspaceRole) {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(workspaceRole));

        teamAccessValidator.validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        verifyNoInteractions(teamMemberRetrieveService);
    }

    @Test
    void should_give_team_admin_access_to_team_admin() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountHasRoleInTeam(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN)).thenReturn(true);

        teamAccessValidator.validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);
    }

    @Test
    void should_refuse_team_admin_access_to_team_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountHasRoleInTeam(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> teamAccessValidator.validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_team_admin_access_in_workspace_of_retrieved_team() {
        TeamDto teamDto = buildTeam();
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(teamMemberRetrieveService.isAccountHasRoleInTeam(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> teamAccessValidator.validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    private TeamDto buildTeam() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        return teamDto;
    }
}
