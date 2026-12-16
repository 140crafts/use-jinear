package co.jinear.core.manager.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import co.jinear.core.model.request.management.AdminWorkspaceInitializeRequest;
import co.jinear.core.model.request.management.AdminWorkspaceMemberAddRequest;
import co.jinear.core.model.request.workspace.WorkspaceTitleUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.management.AdminWorkspaceListingResponse;
import co.jinear.core.model.response.workspace.WorkspaceBaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceMemberListingBaseResponse;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.workspace.WorkspaceDeleteService;
import co.jinear.core.service.workspace.WorkspaceInitializeService;
import co.jinear.core.service.workspace.WorkspaceListingService;
import co.jinear.core.service.workspace.WorkspaceTierService;
import co.jinear.core.service.workspace.WorkspaceUpdateService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminWorkspaceManagerTest extends BaseTest {

    private static final String ADMIN_ACCOUNT_ID = "admin-account-1";
    private static final String TARGET_ACCOUNT_ID = "target-account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_MEMBER_ID = "workspace-member-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceListingService workspaceListingService;
    @Mock
    private WorkspaceInitializeService workspaceInitializeService;
    @Mock
    private WorkspaceUpdateService workspaceUpdateService;
    @Mock
    private WorkspaceTierService workspaceTierService;
    @Mock
    private WorkspaceDeleteService workspaceDeleteService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private AdminWorkspaceManager adminWorkspaceManager;

    @BeforeEach
    void setUp() {
        adminWorkspaceManager = new AdminWorkspaceManager(
                sessionInfoService,
                workspaceListingService,
                workspaceInitializeService,
                workspaceUpdateService,
                workspaceTierService,
                workspaceDeleteService,
                workspaceMemberListingService,
                workspaceMemberRetrieveService,
                workspaceMemberService,
                accountRetrieveService
        );
    }

    @Test
    void should_retrieve_all_workspaces_as_a_page() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        Page<WorkspaceDto> workspaceDtoPage = new PageImpl<>(List.of(workspaceDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceListingService.retrieveAllWorkspaces(3)).thenReturn(workspaceDtoPage);

        AdminWorkspaceListingResponse response = adminWorkspaceManager.retrieveAllWorkspaces(3);

        assertThat(response.getWorkspaceDtoPage().getContent()).containsExactly(workspaceDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceListingService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceListingService).retrieveAllWorkspaces(3);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_initialize_workspace_for_the_requested_owner_with_random_handle_on_collision() {
        AdminWorkspaceInitializeRequest request = new AdminWorkspaceInitializeRequest();
        request.setOwnerAccountId(TARGET_ACCOUNT_ID);
        request.setTitle("Created By Admin");
        request.setDescription("About");
        request.setHandle("created-by-admin");
        request.setVisibility(WorkspaceVisibilityType.HIDDEN_LISTED);
        request.setJoinType(WorkspaceJoinType.NEVER);
        request.setLocale(LocaleType.TR);
        WorkspaceDto workspaceDto = new WorkspaceDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceInitializeService.initializeWorkspace(Mockito.any(WorkspaceInitializeVo.class))).thenReturn(workspaceDto);

        WorkspaceBaseResponse response = adminWorkspaceManager.initializeWorkspace(request);

        assertThat(response.getWorkspace()).isSameAs(workspaceDto);
        ArgumentCaptor<WorkspaceInitializeVo> captor = ArgumentCaptor.forClass(WorkspaceInitializeVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRetrieveService, workspaceInitializeService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(workspaceInitializeService).initializeWorkspace(captor.capture());
        inOrder.verifyNoMoreInteractions();
        WorkspaceInitializeVo initializeVo = captor.getValue();
        assertThat(initializeVo.getOwnerId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(initializeVo.getTitle()).isEqualTo("Created By Admin");
        assertThat(initializeVo.getDescription()).isEqualTo("About");
        assertThat(initializeVo.getHandle()).isEqualTo("created-by-admin");
        assertThat(initializeVo.getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_LISTED);
        assertThat(initializeVo.getJoinType()).isEqualTo(WorkspaceJoinType.NEVER);
        assertThat(initializeVo.getAppendRandomStrOnCollision()).isTrue();
        assertThat(initializeVo.getLocale()).isEqualTo(LocaleType.TR);
    }

    @Test
    void should_not_initialize_workspace_when_owner_does_not_exist() {
        AdminWorkspaceInitializeRequest request = new AdminWorkspaceInitializeRequest();
        request.setOwnerAccountId(TARGET_ACCOUNT_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminWorkspaceManager.initializeWorkspace(request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceInitializeService);
    }

    @Test
    void should_update_workspace_title() {
        WorkspaceTitleUpdateRequest request = new WorkspaceTitleUpdateRequest();
        request.setTitle("Renamed");
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminWorkspaceManager.updateTitle(WORKSPACE_ID, request);

        assertThat(response).isNotNull();
        verify(workspaceUpdateService).updateWorkspaceTitle(WORKSPACE_ID, "Renamed");
    }

    @Test
    void should_update_workspace_tier() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminWorkspaceManager.updateTier(WORKSPACE_ID, WorkspaceTier.PRO);

        assertThat(response).isNotNull();
        verify(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
    }

    @Test
    void should_delete_workspace_on_behalf_of_the_admin() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminWorkspaceManager.deleteWorkspace(WORKSPACE_ID);

        assertThat(response).isNotNull();
        verify(workspaceDeleteService).deleteWorkspace(WORKSPACE_ID, ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_retrieve_workspace_members_with_a_page_size_of_250() {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        Page<WorkspaceMemberDto> memberPage = new PageImpl<>(List.of(workspaceMemberDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveWorkspaceMembersDetailed(WORKSPACE_ID, PageRequest.of(2, 250))).thenReturn(memberPage);

        WorkspaceMemberListingBaseResponse response = adminWorkspaceManager.retrieveWorkspaceMembers(WORKSPACE_ID, 2);

        assertThat(response.getWorkspaceMemberDtoPage().getContent()).containsExactly(workspaceMemberDto);
    }

    @Test
    void should_add_workspace_member_with_the_requested_role_after_the_account_is_checked() {
        AdminWorkspaceMemberAddRequest request = new AdminWorkspaceMemberAddRequest();
        request.setAccountId(TARGET_ACCOUNT_ID);
        request.setRole(WorkspaceAccountRoleType.ADMIN);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminWorkspaceManager.addWorkspaceMember(WORKSPACE_ID, request);

        assertThat(response).isNotNull();
        ArgumentCaptor<InitializeWorkspaceMemberVo> captor = ArgumentCaptor.forClass(InitializeWorkspaceMemberVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRetrieveService, workspaceMemberService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(workspaceMemberService).initializeWorkspaceMember(captor.capture());
        inOrder.verifyNoMoreInteractions();
        InitializeWorkspaceMemberVo memberVo = captor.getValue();
        assertThat(memberVo.getAccountId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(memberVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(memberVo.getRole()).isEqualTo(WorkspaceAccountRoleType.ADMIN);
    }

    @Test
    void should_not_add_workspace_member_when_account_does_not_exist() {
        AdminWorkspaceMemberAddRequest request = new AdminWorkspaceMemberAddRequest();
        request.setAccountId(TARGET_ACCOUNT_ID);
        request.setRole(WorkspaceAccountRoleType.MEMBER);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminWorkspaceManager.addWorkspaceMember(WORKSPACE_ID, request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceMemberService);
    }

    @Test
    void should_remove_a_non_owner_member_without_counting_owners() {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setRole(WorkspaceAccountRoleType.MEMBER);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(workspaceMemberDto);

        BaseResponse response = adminWorkspaceManager.removeWorkspaceMember(WORKSPACE_ID, WORKSPACE_MEMBER_ID);

        assertThat(response).isNotNull();
        verify(workspaceMemberService).deleteWorkspaceMember(WORKSPACE_MEMBER_ID);
        Mockito.verify(workspaceMemberService, Mockito.never()).countWorkspaceMembersWithRole(Mockito.anyString(), Mockito.any(WorkspaceAccountRoleType.class));
    }

    @Test
    void should_remove_an_owner_when_another_owner_exists() {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setRole(WorkspaceAccountRoleType.OWNER);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(workspaceMemberDto);
        when(workspaceMemberService.countWorkspaceMembersWithRole(WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(2L);

        BaseResponse response = adminWorkspaceManager.removeWorkspaceMember(WORKSPACE_ID, WORKSPACE_MEMBER_ID);

        assertThat(response).isNotNull();
        verify(workspaceMemberService).deleteWorkspaceMember(WORKSPACE_MEMBER_ID);
    }

    @Test
    void should_not_remove_the_last_owner() {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setRole(WorkspaceAccountRoleType.OWNER);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(workspaceMemberDto);
        when(workspaceMemberService.countWorkspaceMembersWithRole(WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(1L);

        assertThatThrownBy(() -> adminWorkspaceManager.removeWorkspaceMember(WORKSPACE_ID, WORKSPACE_MEMBER_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.member.last-owner");

        verify(workspaceMemberService, Mockito.never()).deleteWorkspaceMember(Mockito.anyString());
    }

    @Test
    void should_not_remove_a_member_that_is_not_in_the_workspace() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> adminWorkspaceManager.removeWorkspaceMember(WORKSPACE_ID, WORKSPACE_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceMemberService);
    }
}
