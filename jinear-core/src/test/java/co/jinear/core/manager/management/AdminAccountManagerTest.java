package co.jinear.core.manager.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.request.management.AdminAccountCreateRequest;
import co.jinear.core.model.request.management.AdminAccountEmailUpdateRequest;
import co.jinear.core.model.request.management.AdminAccountPasswordUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountRetrieveResponse;
import co.jinear.core.model.response.management.AdminAccountListingResponse;
import co.jinear.core.model.response.project.ProjectMembershipsResponse;
import co.jinear.core.model.response.workspace.AccountWorkspacesResponse;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import co.jinear.core.model.vo.account.password.AccountPasswordVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountEmailUpdateService;
import co.jinear.core.service.account.AccountInitializeService;
import co.jinear.core.service.account.AccountPasswordService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.session.AccountAccessEndService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminAccountManagerTest extends BaseTest {

    private static final String ADMIN_ACCOUNT_ID = "admin-account-1";
    private static final String TARGET_ACCOUNT_ID = "target-account-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountInitializeService accountInitializeService;
    @Mock
    private AccountPasswordService accountPasswordService;
    @Mock
    private AccountEmailUpdateService accountEmailUpdateService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private AccountAccessEndService accountAccessEndService;

    private AdminAccountManager adminAccountManager;

    @BeforeEach
    void setUp() {
        adminAccountManager = new AdminAccountManager(
                sessionInfoService,
                accountRetrieveService,
                accountInitializeService,
                accountPasswordService,
                accountEmailUpdateService,
                workspaceMemberListingService,
                projectMemberRetrieveService,
                accountAccessEndService
        );
    }

    @Test
    void should_retrieve_all_accounts_as_a_page() {
        AccountDto accountDto = new AccountDto();
        Page<AccountDto> accountDtoPage = new PageImpl<>(List.of(accountDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(accountRetrieveService.retrieveAllAccounts(2)).thenReturn(accountDtoPage);

        AdminAccountListingResponse response = adminAccountManager.retrieveAllAccounts(2);

        assertThat(response.getAccountDtoPage().getContent()).containsExactly(accountDto);
        assertThat(response.getAccountDtoPage().getTotalElements()).isEqualTo(1L);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountRetrieveService).retrieveAllAccounts(2);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_create_a_confirmed_account_with_password_change_required_and_without_initial_workspace() {
        AdminAccountCreateRequest request = new AdminAccountCreateRequest();
        request.setEmail("created@jinear.test");
        request.setPassword("created-password");
        request.setLocale(LocaleType.TR);
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(TARGET_ACCOUNT_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(accountInitializeService.initializeAccount(Mockito.any(AccountInitializeVo.class))).thenReturn(accountDto);

        AccountRetrieveResponse response = adminAccountManager.createAccount(request);

        assertThat(response.getAccountDto()).isSameAs(accountDto);
        ArgumentCaptor<AccountInitializeVo> captor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        verify(accountInitializeService).initializeAccount(captor.capture());
        AccountInitializeVo initializeVo = captor.getValue();
        assertThat(initializeVo.getEmail()).isEqualTo("created@jinear.test");
        assertThat(initializeVo.getPassword()).isEqualTo("created-password");
        assertThat(initializeVo.getEmailConfirmed()).isTrue();
        assertThat(initializeVo.getInitialWorkspaceCreationSkipped()).isTrue();
        assertThat(initializeVo.getPasswordChangeRequired()).isTrue();
        assertThat(initializeVo.getLocale()).isEqualTo(LocaleType.TR);
    }

    @Test
    void should_update_password_as_auto_generated_and_change_required_after_the_account_is_checked() {
        AdminAccountPasswordUpdateRequest request = new AdminAccountPasswordUpdateRequest();
        request.setNewPassword("brand-new-password");
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminAccountManager.updatePassword(TARGET_ACCOUNT_ID, request);

        assertThat(response).isNotNull();
        ArgumentCaptor<AccountPasswordVo> captor = ArgumentCaptor.forClass(AccountPasswordVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRetrieveService, accountPasswordService, accountAccessEndService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(accountPasswordService).updateAccountPassword(captor.capture());
        inOrder.verify(accountAccessEndService).endAllBrowserSessionsAndConnections(TARGET_ACCOUNT_ID, SessionEndReason.PASSWORD_SET_BY_ADMIN);
        inOrder.verifyNoMoreInteractions();
        AccountPasswordVo passwordVo = captor.getValue();
        assertThat(passwordVo.getAccountId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(passwordVo.getClearText()).isEqualTo("brand-new-password");
        assertThat(passwordVo.getAutoGenerated()).isTrue();
        assertThat(passwordVo.getChangeRequired()).isTrue();
    }

    @Test
    void should_not_update_password_when_account_does_not_exist() {
        AdminAccountPasswordUpdateRequest request = new AdminAccountPasswordUpdateRequest();
        request.setNewPassword("brand-new-password");
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminAccountManager.updatePassword(TARGET_ACCOUNT_ID, request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(accountPasswordService, accountAccessEndService);
    }

    @Test
    void should_retrieve_workspace_memberships_after_the_account_is_checked() {
        DetailedWorkspaceMemberDto membership = new DetailedWorkspaceMemberDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(TARGET_ACCOUNT_ID)).thenReturn(List.of(membership));

        AccountWorkspacesResponse response = adminAccountManager.retrieveWorkspaceMemberships(TARGET_ACCOUNT_ID);

        assertThat(response.getWorkspaces()).containsExactly(membership);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRetrieveService, workspaceMemberListingService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(workspaceMemberListingService).retrieveAccountsWorkspaceMemberships(TARGET_ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_workspace_memberships_when_account_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminAccountManager.retrieveWorkspaceMemberships(TARGET_ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceMemberListingService);
    }

    @Test
    void should_update_email_of_target_account_on_behalf_of_admin() {
        AdminAccountEmailUpdateRequest request = new AdminAccountEmailUpdateRequest();
        request.setEmail("new@jinear.test");
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminAccountManager.updateEmail(TARGET_ACCOUNT_ID, request);

        assertThat(response).isNotNull();
        verify(accountEmailUpdateService).updateEmail(TARGET_ACCOUNT_ID, "new@jinear.test", ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_retrieve_project_memberships_after_the_account_is_checked() {
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(TARGET_ACCOUNT_ID)).thenReturn(List.of(projectMemberDto));

        ProjectMembershipsResponse response = adminAccountManager.retrieveProjectMemberships(TARGET_ACCOUNT_ID);

        assertThat(response.getProjectMemberDtoList()).containsExactly(projectMemberDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRetrieveService, projectMemberRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveAllProjectMembershipsOfAnAccount(TARGET_ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_project_memberships_when_account_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminAccountManager.retrieveProjectMemberships(TARGET_ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberRetrieveService);
    }
}
