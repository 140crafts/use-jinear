package co.jinear.core.validator.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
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

class ProjectAccessValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "ws-1";
    private static final String TEAM_ID = "team-1";

    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;

    private ProjectAccessValidator projectAccessValidator;

    @BeforeEach
    void setUp() {
        projectAccessValidator = new ProjectAccessValidator(workspaceMemberRetrieveService, projectMemberRetrieveService, projectRetrieveService);
    }

    @Test
    void should_give_team_access_but_not_team_membership_to_workspace_admin_outside_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.ADMIN));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectMember(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_pass_team_member_check_for_team_member() {
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        projectAccessValidator.validateProjectMember(ACCOUNT_ID, TEAM_ID);
    }

    @Test
    void should_give_team_access_to_workspace_owner_without_membership_lookup() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.OWNER));

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_give_team_access_to_workspace_member_in_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);
    }

    @Test
    void should_refuse_team_access_to_workspace_member_outside_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_refuse_team_access_to_account_outside_the_workspace() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_team_access_in_workspace_of_retrieved_team() {
        TeamDto teamDto = buildTeam();
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAccess(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_team_access_in_workspace_of_given_team() {
        TeamDto teamDto = buildTeam();
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.ADMIN));

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, teamDto);

        verifyNoInteractions(projectRetrieveService);
    }

    @Test
    void should_pass_when_all_accounts_are_team_members() {
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(projectMemberRetrieveService.isAllProjectMember(accountIds, TEAM_ID)).thenReturn(true);

        projectAccessValidator.validateAllHasProjectAccess(accountIds, TEAM_ID);
    }

    @Test
    void should_throw_exception_when_any_account_is_not_team_member() {
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(projectMemberRetrieveService.isAllProjectMember(accountIds, TEAM_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateAllHasProjectAccess(accountIds, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_return_team_access_for_team_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        boolean teamAccess = projectAccessValidator.checkProjectAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAccess).isTrue();
    }

    @Test
    void should_return_no_team_access_for_member_outside_the_team() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        boolean teamAccess = projectAccessValidator.checkProjectAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAccess).isFalse();
    }

    @Test
    void should_return_team_admin_access_for_team_admin() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN)).thenReturn(true);

        boolean teamAdminAccess = projectAccessValidator.checkProjectAdminAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAdminAccess).isTrue();
    }

    @Test
    void should_return_team_admin_access_for_workspace_owner() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.OWNER));

        boolean teamAdminAccess = projectAccessValidator.checkProjectAdminAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAdminAccess).isTrue();
        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_return_no_team_admin_access_for_team_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN)).thenReturn(false);

        boolean teamAdminAccess = projectAccessValidator.checkProjectAdminAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThat(teamAdminAccess).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceAccountRoleType.class, names = {"OWNER", "ADMIN"})
    void should_give_team_admin_access_to_workspace_owner_or_admin(WorkspaceAccountRoleType workspaceRole) {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(workspaceRole));

        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_give_team_admin_access_to_team_admin() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN)).thenReturn(true);

        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);
    }

    @Test
    void should_refuse_team_admin_access_to_team_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_team_admin_access_in_workspace_of_retrieved_team() {
        TeamDto teamDto = buildTeam();
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAdminAccess(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NoAccessException.class);
    }

    private TeamDto buildTeam() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        return teamDto;
    }
}
