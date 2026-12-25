package co.jinear.core.validator.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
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
    private static final String PROJECT_ID = "project-1";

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
    void should_give_project_access_but_not_project_membership_to_workspace_admin_outside_the_project() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.ADMIN));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(false);

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectMember(ACCOUNT_ID, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_pass_project_member_check_for_project_member() {
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(true);

        projectAccessValidator.validateProjectMember(ACCOUNT_ID, PROJECT_ID);
    }

    @Test
    void should_give_project_access_to_workspace_owner_without_membership_lookup() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.OWNER));

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_give_project_access_to_workspace_member_in_the_project() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(true);

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_refuse_project_access_to_workspace_member_outside_the_project() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_refuse_project_access_to_account_outside_the_workspace() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_project_access_in_workspace_of_retrieved_project() {
        ProjectDto projectDto = buildProject();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAccess(ACCOUNT_ID, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_project_access_in_workspace_of_given_project() {
        ProjectDto projectDto = buildProject();
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.ADMIN));

        projectAccessValidator.validateProjectAccess(ACCOUNT_ID, projectDto);

        verifyNoInteractions(projectRetrieveService);
    }

    @Test
    void should_pass_when_all_accounts_are_project_members() {
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(projectMemberRetrieveService.isAllProjectMember(accountIds, PROJECT_ID)).thenReturn(true);

        projectAccessValidator.validateAllHasProjectAccess(accountIds, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_any_account_is_not_project_member() {
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(projectMemberRetrieveService.isAllProjectMember(accountIds, PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateAllHasProjectAccess(accountIds, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_return_project_access_for_project_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(true);

        boolean projectAccess = projectAccessValidator.checkProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThat(projectAccess).isTrue();
    }

    @Test
    void should_return_no_project_access_for_member_outside_the_project() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID)).thenReturn(false);

        boolean projectAccess = projectAccessValidator.checkProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThat(projectAccess).isFalse();
    }

    @Test
    void should_return_project_admin_access_for_project_admin() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN)).thenReturn(true);

        boolean projectAdminAccess = projectAccessValidator.checkProjectAdminAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThat(projectAdminAccess).isTrue();
    }

    @Test
    void should_return_project_admin_access_for_workspace_owner() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.OWNER));

        boolean projectAdminAccess = projectAccessValidator.checkProjectAdminAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThat(projectAdminAccess).isTrue();
        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_return_no_project_admin_access_for_project_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN)).thenReturn(false);

        boolean projectAdminAccess = projectAccessValidator.checkProjectAdminAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThat(projectAdminAccess).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceAccountRoleType.class, names = {"OWNER", "ADMIN"})
    void should_give_project_admin_access_to_workspace_owner_or_admin(WorkspaceAccountRoleType workspaceRole) {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(workspaceRole));

        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_give_project_admin_access_to_project_admin() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN)).thenReturn(true);

        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_refuse_project_admin_access_to_project_member() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_check_project_admin_access_in_workspace_of_retrieved_project() {
        ProjectDto projectDto = buildProject();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(WorkspaceAccountRoleType.MEMBER));
        when(projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> projectAccessValidator.validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    private ProjectDto buildProject() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        return projectDto;
    }
}
