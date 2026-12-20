package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceSettingDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.vo.workspace.DeleteWorkspaceMemberVo;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.workspace.WorkspaceDisplayPreferenceService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberActivityService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceMemberManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_USERNAME = "acme";
    private static final String WORKSPACE_MEMBER_ID = "workspace-member-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    @Mock
    private WorkspaceMemberActivityService workspaceMemberActivityService;

    private WorkspaceMemberManager workspaceMemberManager;

    @BeforeEach
    void setUp() {
        workspaceMemberManager = new WorkspaceMemberManager(
                workspaceRetrieveService,
                workspaceMemberService,
                workspaceMemberRetrieveService,
                sessionInfoService,
                passiveService,
                workspaceTierValidator,
                workspaceValidator,
                workspaceDisplayPreferenceService,
                workspaceMemberActivityService
        );
    }

    @Test
    void should_join_public_workspace_as_member_and_initialize_activity() {
        WorkspaceDto workspaceDto = buildWorkspaceDto(WorkspaceJoinType.PUBLIC);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);

        BaseResponse response = workspaceMemberManager.joinWorkspace(WORKSPACE_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<InitializeWorkspaceMemberVo> voCaptor = ArgumentCaptor.forClass(InitializeWorkspaceMemberVo.class);
        InOrder inOrder = Mockito.inOrder(workspaceTierValidator, workspaceMemberService, workspaceMemberActivityService);
        inOrder.verify(workspaceTierValidator).validateWorkspaceCanAddMember(workspaceDto);
        inOrder.verify(workspaceMemberService).initializeWorkspaceMember(voCaptor.capture());
        inOrder.verify(workspaceMemberActivityService).initializeWorkspaceMemberJoinedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);
        InitializeWorkspaceMemberVo initializeWorkspaceMemberVo = voCaptor.getValue();
        assertThat(initializeWorkspaceMemberVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeWorkspaceMemberVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeWorkspaceMemberVo.getRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceJoinType.class, names = "PUBLIC", mode = EnumSource.Mode.EXCLUDE)
    void should_throw_exception_when_joining_workspace_that_is_not_public(WorkspaceJoinType joinType) {
        WorkspaceDto workspaceDto = buildWorkspaceDto(joinType);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);

        assertThatThrownBy(() -> workspaceMemberManager.joinWorkspace(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceTierValidator, workspaceMemberService, workspaceMemberActivityService);
    }

    @Test
    void should_throw_exception_when_joining_workspace_without_settings() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);

        assertThatThrownBy(() -> workspaceMemberManager.joinWorkspace(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceMemberService);
    }

    @Test
    void should_throw_exception_when_joining_workspace_that_reached_its_tier_limit() {
        WorkspaceDto workspaceDto = buildWorkspaceDto(WorkspaceJoinType.PUBLIC);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        doThrow(new WorkspaceExceedsTierLimitsException()).when(workspaceTierValidator).validateWorkspaceCanAddMember(workspaceDto);

        assertThatThrownBy(() -> workspaceMemberManager.joinWorkspace(WORKSPACE_ID))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);

        verifyNoInteractions(workspaceMemberService);
    }

    @Test
    void should_leave_workspace_assign_passive_ownership_to_leaving_account_and_initialize_activity_with_role_before_leave() {
        WorkspaceDto workspaceDto = buildWorkspaceDto(WorkspaceJoinType.NEVER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME)).thenReturn(workspaceDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.ADMIN);
        when(workspaceMemberService.deleteWorkspaceMember(any(DeleteWorkspaceMemberVo.class))).thenReturn(PASSIVE_ID);

        BaseResponse response = workspaceMemberManager.leaveWorkspace(WORKSPACE_USERNAME);

        assertThat(response).isNotNull();
        ArgumentCaptor<DeleteWorkspaceMemberVo> voCaptor = ArgumentCaptor.forClass(DeleteWorkspaceMemberVo.class);
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, workspaceMemberRetrieveService, passiveService, workspaceMemberActivityService);
        inOrder.verify(workspaceMemberService).validateAccountIsNotWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceMemberRetrieveService).retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceMemberService).deleteWorkspaceMember(voCaptor.capture());
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
        inOrder.verify(workspaceMemberActivityService).initializeWorkspaceMemberLeftActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, ACCOUNT_ID, WorkspaceAccountRoleType.ADMIN);
        DeleteWorkspaceMemberVo deleteWorkspaceMemberVo = voCaptor.getValue();
        assertThat(deleteWorkspaceMemberVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(deleteWorkspaceMemberVo.getAccountId()).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_workspace_owner_tries_to_leave() {
        WorkspaceDto workspaceDto = buildWorkspaceDto(WorkspaceJoinType.NEVER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME)).thenReturn(workspaceDto);
        doThrow(new BusinessException()).when(workspaceMemberService).validateAccountIsNotWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceMemberManager.leaveWorkspace(WORKSPACE_USERNAME))
                .isInstanceOf(BusinessException.class);

        verify(workspaceMemberService, never()).deleteWorkspaceMember(any(DeleteWorkspaceMemberVo.class));
        verifyNoInteractions(passiveService, workspaceMemberActivityService);
    }

    @Test
    void should_kick_workspace_member_and_initialize_activity_when_account_is_owner_or_admin() {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setAccountId(OTHER_ACCOUNT_ID);
        workspaceMemberDto.setRole(WorkspaceAccountRoleType.MEMBER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(workspaceMemberDto);
        when(workspaceMemberService.deleteWorkspaceMember(WORKSPACE_MEMBER_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = workspaceMemberManager.kick(WORKSPACE_ID, WORKSPACE_MEMBER_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, workspaceMemberRetrieveService, passiveService, workspaceMemberActivityService);
        inOrder.verify(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, List.of(WorkspaceAccountRoleType.OWNER, WorkspaceAccountRoleType.ADMIN));
        inOrder.verify(workspaceMemberRetrieveService).retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID);
        inOrder.verify(workspaceMemberService).deleteWorkspaceMember(WORKSPACE_MEMBER_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
        inOrder.verify(workspaceMemberActivityService).initializeWorkspaceMemberRemovedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, OTHER_ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);
    }

    @Test
    void should_throw_exception_when_kicking_without_owner_or_admin_role() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, List.of(WorkspaceAccountRoleType.OWNER, WorkspaceAccountRoleType.ADMIN));

        assertThatThrownBy(() -> workspaceMemberManager.kick(WORKSPACE_ID, WORKSPACE_MEMBER_ID))
                .isInstanceOf(BusinessException.class);

        verify(workspaceMemberService, never()).deleteWorkspaceMember(anyString());
        verifyNoInteractions(workspaceMemberRetrieveService, passiveService, workspaceMemberActivityService);
    }

    @Test
    void should_throw_exception_when_kicked_membership_is_not_in_workspace() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> workspaceMemberManager.kick(WORKSPACE_ID, WORKSPACE_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);

        verify(workspaceMemberService, never()).deleteWorkspaceMember(anyString());
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_transfer_workspace_ownership_and_initialize_activity_when_account_is_owner_and_target_is_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);

        BaseResponse response = workspaceMemberManager.transferWorkspaceOwnership(WORKSPACE_ID, OTHER_ACCOUNT_ID);

        assertThat(response).isNull();
        InOrder inOrder = Mockito.inOrder(workspaceValidator, workspaceMemberService, workspaceMemberActivityService);
        inOrder.verify(workspaceValidator).validateWorkspaceRoles(ACCOUNT_ID, WORKSPACE_ID, List.of(WorkspaceAccountRoleType.OWNER));
        inOrder.verify(workspaceValidator).validateHasAccess(OTHER_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceMemberService).transferWorkspaceOwnership(WORKSPACE_ID, ACCOUNT_ID, OTHER_ACCOUNT_ID);
        inOrder.verify(workspaceMemberActivityService).initializeWorkspaceOwnershipTransferredActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, ACCOUNT_ID, OTHER_ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_transferring_ownership_without_owner_role() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateWorkspaceRoles(ACCOUNT_ID, WORKSPACE_ID, List.of(WorkspaceAccountRoleType.OWNER));

        assertThatThrownBy(() -> workspaceMemberManager.transferWorkspaceOwnership(WORKSPACE_ID, OTHER_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceMemberService, workspaceMemberActivityService);
    }

    @Test
    void should_throw_exception_when_transferring_ownership_to_account_outside_workspace() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(OTHER_ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceMemberManager.transferWorkspaceOwnership(WORKSPACE_ID, OTHER_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceMemberService, workspaceMemberActivityService);
    }

    private WorkspaceDto buildWorkspaceDto(WorkspaceJoinType joinType) {
        WorkspaceSettingDto workspaceSettingDto = new WorkspaceSettingDto();
        workspaceSettingDto.setJoinType(joinType);
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        workspaceDto.setUsername(WORKSPACE_USERNAME);
        workspaceDto.setSettings(workspaceSettingDto);
        return workspaceDto;
    }
}
