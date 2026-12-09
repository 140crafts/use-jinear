package co.jinear.core.validator.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceSettingDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceContentVisibilityType;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_MEMBER_ID = "workspace-member-1";
    private static final String NOT_A_MEMBER_MESSAGE = "workspace.not-a-member";

    @Mock
    private WorkspaceMemberService workspaceMemberService;

    private WorkspaceValidator workspaceValidator;

    @BeforeEach
    void setUp() {
        workspaceValidator = new WorkspaceValidator(workspaceMemberService);
    }

    @Test
    void should_pass_when_account_is_workspace_member() {
        workspaceValidator.validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        verify(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_account_is_not_workspace_member() {
        doThrow(new BusinessException(NOT_A_MEMBER_MESSAGE)).when(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceValidator.validateHasAccess(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage(NOT_A_MEMBER_MESSAGE);
    }

    @Test
    void should_check_membership_in_workspace_of_given_dto() {
        WorkspaceDto workspaceDto = buildWorkspace(WorkspaceContentVisibilityType.VISIBLE);

        workspaceValidator.validateHasAccess(ACCOUNT_ID, workspaceDto);

        verify(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_return_workspace_membership() {
        when(workspaceMemberService.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        boolean member = workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(member).isTrue();
    }

    @Test
    void should_check_membership_when_workspace_content_is_hidden() {
        WorkspaceDto workspaceDto = buildWorkspace(WorkspaceContentVisibilityType.HIDDEN);
        doThrow(new BusinessException(NOT_A_MEMBER_MESSAGE)).when(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceValidator.validateHasContentAccess(ACCOUNT_ID, workspaceDto))
                .isInstanceOf(BusinessException.class)
                .hasMessage(NOT_A_MEMBER_MESSAGE);
    }

    @Test
    void should_skip_membership_check_when_workspace_content_is_visible() {
        WorkspaceDto workspaceDto = buildWorkspace(WorkspaceContentVisibilityType.VISIBLE);

        workspaceValidator.validateHasContentAccess(ACCOUNT_ID, workspaceDto);

        verifyNoInteractions(workspaceMemberService);
    }

    @Test
    void should_delegate_role_check_to_workspace_member_service() {
        List<WorkspaceAccountRoleType> roleTypes = List.of(WorkspaceAccountRoleType.ADMIN, WorkspaceAccountRoleType.OWNER);
        doThrow(new BusinessException()).when(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, roleTypes);

        assertThatThrownBy(() -> workspaceValidator.validateWorkspaceRoles(ACCOUNT_ID, WORKSPACE_ID, roleTypes))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_pass_admin_access_when_member_is_admin_or_owner() {
        when(workspaceMemberService.doesAccountHaveWorkspaceAdminAccess(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        workspaceValidator.validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        verify(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_member_is_not_admin_or_owner() {
        when(workspaceMemberService.doesAccountHaveWorkspaceAdminAccess(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> workspaceValidator.validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_for_admin_access_when_account_is_not_member() {
        doThrow(new BusinessException(NOT_A_MEMBER_MESSAGE)).when(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceValidator.validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage(NOT_A_MEMBER_MESSAGE);
    }

    @Test
    void should_return_workspace_admin_or_owner_flag() {
        when(workspaceMemberService.doesAccountHaveWorkspaceAdminAccess(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        boolean adminOrOwner = workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(adminOrOwner).isTrue();
    }

    @Test
    void should_pass_when_workspace_member_id_is_in_workspace() {
        when(workspaceMemberService.checkWorkspaceMemberExistsInWorkspace(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(true);

        workspaceValidator.validateWorkspaceMemberIdIsInWorkspace(WORKSPACE_MEMBER_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_workspace_member_id_is_not_in_workspace() {
        when(workspaceMemberService.checkWorkspaceMemberExistsInWorkspace(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> workspaceValidator.validateWorkspaceMemberIdIsInWorkspace(WORKSPACE_MEMBER_ID, WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_validate_all_accounts_as_a_set() {
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID, ACCOUNT_ID);

        workspaceValidator.validateAllHasAccess(accountIds, WORKSPACE_ID);

        verify(workspaceMemberService).validateAllHasAccess(WORKSPACE_ID, Set.of(ACCOUNT_ID, OTHER_ACCOUNT_ID));
    }

    private WorkspaceDto buildWorkspace(WorkspaceContentVisibilityType contentVisibility) {
        WorkspaceSettingDto workspaceSettingDto = new WorkspaceSettingDto();
        workspaceSettingDto.setContentVisibility(contentVisibility);
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        workspaceDto.setSettings(workspaceSettingDto);
        return workspaceDto;
    }
}
