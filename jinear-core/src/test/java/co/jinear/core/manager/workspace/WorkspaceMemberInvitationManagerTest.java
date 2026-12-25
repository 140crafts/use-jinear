package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceInvitationInfoResponseConverter;
import co.jinear.core.converter.workspace.WorkspaceInvitationInitializeVoConverter;
import co.jinear.core.converter.workspace.WorkspaceInvitationRespondVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationDto;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationInfoDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.workspace.WorkspaceMemberInvitationRespondRequest;
import co.jinear.core.model.request.workspace.WorkspaceMemberInviteRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceInvitationInfoResponse;
import co.jinear.core.model.response.workspace.WorkspaceInvitationListingResponse;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationInitializeVo;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationRespondVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.workspace.member.WorkspaceInvitationListingService;
import co.jinear.core.service.workspace.member.WorkspaceInvitationOperationService;
import co.jinear.core.service.workspace.member.WorkspaceInvitationRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.validator.workspace.WorkspaceInvitationValidator;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceMemberInvitationManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String INVITED_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String INVITATION_ID = "invitation-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String EMAIL = "guest@jinear.test";
    private static final String TOKEN = "token-1";
    private static final List<WorkspaceAccountRoleType> ADMIN_ROLES = List.of(WorkspaceAccountRoleType.OWNER, WorkspaceAccountRoleType.ADMIN);

    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceInvitationOperationService workspaceInvitationOperationService;
    @Mock
    private WorkspaceInvitationInitializeVoConverter workspaceInvitationInitializeVoConverter;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private WorkspaceInvitationRespondVoConverter workspaceInvitationRespondVoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private WorkspaceInvitationInfoResponseConverter workspaceInvitationInfoResponseConverter;
    @Mock
    private WorkspaceInvitationListingService workspaceInvitationListingService;
    @Mock
    private WorkspaceInvitationRetrieveService workspaceInvitationRetrieveService;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private WorkspaceInvitationValidator workspaceInvitationValidator;
    @Mock
    private PassiveService passiveService;

    private WorkspaceMemberInvitationManager workspaceMemberInvitationManager;

    @BeforeEach
    void setUp() {
        workspaceMemberInvitationManager = new WorkspaceMemberInvitationManager(
                workspaceMemberService,
                sessionInfoService,
                workspaceInvitationOperationService,
                workspaceInvitationInitializeVoConverter,
                workspaceValidator,
                workspaceInvitationRespondVoConverter,
                accountRetrieveService,
                workspaceInvitationInfoResponseConverter,
                workspaceInvitationListingService,
                workspaceInvitationRetrieveService,
                workspaceTierValidator,
                workspaceInvitationValidator,
                passiveService
        );
    }

    @Test
    void should_list_active_invitations_when_account_is_owner_or_admin() {
        WorkspaceInvitationDto workspaceInvitationDto = new WorkspaceInvitationDto();
        Page<WorkspaceInvitationDto> invitationPage = new PageImpl<>(List.of(workspaceInvitationDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceInvitationListingService.retrieveActiveInvitations(WORKSPACE_ID, 1)).thenReturn(invitationPage);

        WorkspaceInvitationListingResponse response = workspaceMemberInvitationManager.listInvitations(WORKSPACE_ID, 1);

        assertThat(response.getWorkspaceInvitationDtoList().getContent()).containsExactly(workspaceInvitationDto);
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, workspaceInvitationListingService);
        inOrder.verify(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);
        inOrder.verify(workspaceInvitationListingService).retrieveActiveInvitations(WORKSPACE_ID, 1);
    }

    @Test
    void should_throw_exception_when_listing_invitations_without_owner_or_admin_role() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);

        assertThatThrownBy(() -> workspaceMemberInvitationManager.listInvitations(WORKSPACE_ID, 0))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceInvitationListingService);
    }

    @Test
    void should_invite_new_email_after_all_checks_pass() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WorkspaceAccountRoleType.MEMBER);
        WorkspaceInvitationInitializeVo workspaceInvitationInitializeVo = new WorkspaceInvitationInitializeVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(workspaceInvitationInitializeVoConverter.convert(request, ACCOUNT_ID)).thenReturn(workspaceInvitationInitializeVo);

        BaseResponse response = workspaceMemberInvitationManager.invite(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, workspaceInvitationValidator, workspaceTierValidator, accountRetrieveService, workspaceInvitationOperationService);
        inOrder.verify(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);
        inOrder.verify(workspaceInvitationValidator).validateActiveInviteExists(WORKSPACE_ID, EMAIL);
        inOrder.verify(workspaceTierValidator).validateWorkspaceCanAddMember(WORKSPACE_ID);
        inOrder.verify(accountRetrieveService).retrieveByEmailOptional(EMAIL);
        inOrder.verify(workspaceInvitationOperationService).initializeInvitation(workspaceInvitationInitializeVo);
        verify(workspaceMemberService, never()).isAccountWorkspaceMember(any(), any());
    }

    @Test
    void should_invite_existing_account_that_is_not_workspace_member() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WorkspaceAccountRoleType.ADMIN);
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(INVITED_ACCOUNT_ID);
        WorkspaceInvitationInitializeVo workspaceInvitationInitializeVo = new WorkspaceInvitationInitializeVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));
        when(workspaceMemberService.isAccountWorkspaceMember(INVITED_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Boolean.FALSE);
        when(workspaceInvitationInitializeVoConverter.convert(request, ACCOUNT_ID)).thenReturn(workspaceInvitationInitializeVo);

        workspaceMemberInvitationManager.invite(request);

        verify(workspaceInvitationOperationService).initializeInvitation(workspaceInvitationInitializeVo);
    }

    @Test
    void should_throw_exception_when_invited_account_is_already_workspace_member() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WorkspaceAccountRoleType.MEMBER);
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(INVITED_ACCOUNT_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));
        when(workspaceMemberService.isAccountWorkspaceMember(INVITED_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Boolean.TRUE);

        assertThatThrownBy(() -> workspaceMemberInvitationManager.invite(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.invitation.account-already-member");

        verifyNoInteractions(workspaceInvitationInitializeVoConverter, workspaceInvitationOperationService);
    }

    @Test
    void should_throw_exception_when_invitation_is_for_owner_role() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WorkspaceAccountRoleType.OWNER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> workspaceMemberInvitationManager.invite(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountRetrieveService, workspaceInvitationOperationService);
    }

    @Test
    void should_throw_exception_when_inviting_without_owner_or_admin_role() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WorkspaceAccountRoleType.MEMBER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);

        assertThatThrownBy(() -> workspaceMemberInvitationManager.invite(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceInvitationValidator, workspaceTierValidator, workspaceInvitationOperationService);
    }

    @Test
    void should_throw_exception_when_active_invitation_exists_for_email() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WorkspaceAccountRoleType.MEMBER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.invitation.active-invitation-exists")).when(workspaceInvitationValidator).validateActiveInviteExists(WORKSPACE_ID, EMAIL);

        assertThatThrownBy(() -> workspaceMemberInvitationManager.invite(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.invitation.active-invitation-exists");

        verifyNoInteractions(workspaceTierValidator, workspaceInvitationOperationService);
    }

    @Test
    void should_throw_exception_when_workspace_cannot_add_member() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WorkspaceAccountRoleType.MEMBER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new WorkspaceExceedsTierLimitsException()).when(workspaceTierValidator).validateWorkspaceCanAddMember(WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceMemberInvitationManager.invite(request))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);

        verifyNoInteractions(workspaceInvitationOperationService);
    }

    @Test
    void should_delete_invitation_and_assign_passive_ownership() {
        WorkspaceInvitationDto workspaceInvitationDto = new WorkspaceInvitationDto();
        workspaceInvitationDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceInvitationRetrieveService.retrieve(INVITATION_ID)).thenReturn(workspaceInvitationDto);
        when(workspaceInvitationOperationService.deleteInvitation(INVITATION_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = workspaceMemberInvitationManager.delete(INVITATION_ID);

        assertThat(response).isNull();
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, workspaceInvitationOperationService, passiveService);
        inOrder.verify(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);
        inOrder.verify(workspaceInvitationOperationService).deleteInvitation(INVITATION_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_deleting_invitation_without_owner_or_admin_role() {
        WorkspaceInvitationDto workspaceInvitationDto = new WorkspaceInvitationDto();
        workspaceInvitationDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceInvitationRetrieveService.retrieve(INVITATION_ID)).thenReturn(workspaceInvitationDto);
        doThrow(new BusinessException()).when(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);

        assertThatThrownBy(() -> workspaceMemberInvitationManager.delete(INVITATION_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceInvitationOperationService, passiveService);
    }

    @Test
    void should_retrieve_invitation_info_by_token() {
        WorkspaceInvitationInfoDto workspaceInvitationInfoDto = new WorkspaceInvitationInfoDto();
        WorkspaceInvitationInfoResponse workspaceInvitationInfoResponse = new WorkspaceInvitationInfoResponse();
        when(workspaceInvitationOperationService.retrieveInvitationInfo(TOKEN)).thenReturn(workspaceInvitationInfoDto);
        when(workspaceInvitationInfoResponseConverter.convert(workspaceInvitationInfoDto)).thenReturn(workspaceInvitationInfoResponse);

        WorkspaceInvitationInfoResponse response = workspaceMemberInvitationManager.retrieveInvitationInfo(TOKEN);

        assertThat(response).isSameAs(workspaceInvitationInfoResponse);
        verify(sessionInfoService).currentAccountIdInclAnonymous();
    }

    @Test
    void should_respond_invitation_with_current_account_and_its_session_id_when_session_exists() {
        WorkspaceMemberInvitationRespondRequest request = new WorkspaceMemberInvitationRespondRequest();
        Optional<String> currentAccountId = Optional.of(ACCOUNT_ID);
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = new WorkspaceInvitationRespondVo();
        when(sessionInfoService.currentAccountIdOptional()).thenReturn(currentAccountId);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceInvitationRespondVoConverter.convert(request, currentAccountId, SESSION_ID, accountRetrieveService)).thenReturn(workspaceInvitationRespondVo);

        BaseResponse response = workspaceMemberInvitationManager.respondInvitation(request);

        assertThat(response).isNotNull();
        verify(workspaceInvitationOperationService).decideAndFinalizeInvitation(workspaceInvitationRespondVo);
    }

    @Test
    void should_respond_invitation_without_session_and_not_read_session_id() {
        WorkspaceMemberInvitationRespondRequest request = new WorkspaceMemberInvitationRespondRequest();
        Optional<String> currentAccountId = Optional.empty();
        WorkspaceInvitationRespondVo workspaceInvitationRespondVo = new WorkspaceInvitationRespondVo();
        when(sessionInfoService.currentAccountIdOptional()).thenReturn(currentAccountId);
        when(workspaceInvitationRespondVoConverter.convert(request, currentAccountId, null, accountRetrieveService)).thenReturn(workspaceInvitationRespondVo);

        workspaceMemberInvitationManager.respondInvitation(request);

        verify(workspaceInvitationOperationService).decideAndFinalizeInvitation(workspaceInvitationRespondVo);
        verify(sessionInfoService, never()).currentAccountSessionId();
    }

    private WorkspaceMemberInviteRequest buildInviteRequest(WorkspaceAccountRoleType forRole) {
        WorkspaceMemberInviteRequest request = new WorkspaceMemberInviteRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setEmail(EMAIL);
        request.setInitialProjectId("project-1");
        request.setForRole(forRole);
        return request;
    }
}
