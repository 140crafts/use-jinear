package co.jinear.core.service.account;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.account.AccountRole;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import co.jinear.core.model.vo.account.password.AccountPasswordVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ManagementAccountOperationServiceTest extends BaseTest {

    private static final String ADMIN_EMAIL = "admin@jinear.test";
    private static final String ADMIN_PASSWORD = "admin-password";
    private static final String ADMIN_ACCOUNT_ID = "account-admin";
    private static final String OTHER_ADMIN_EMAIL = "old-admin@jinear.test";
    private static final String OTHER_ADMIN_ACCOUNT_ID = "account-old-admin";

    @Mock
    private AccountRoleService accountRoleService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountInitializeService accountInitializeService;
    @Mock
    private AccountPasswordService accountPasswordService;
    @Mock
    private AccountUpdateService accountUpdateService;
    @Mock
    private ManagementAccountLockService managementAccountLockService;

    private GenericJinearProperties genericJinearProperties;
    private ManagementAccountOperationService managementAccountOperationService;

    @BeforeEach
    void setUp() {
        genericJinearProperties = new GenericJinearProperties();
        managementAccountOperationService = new ManagementAccountOperationService(
                genericJinearProperties,
                accountRoleService,
                accountRetrieveService,
                accountInitializeService,
                accountPasswordService,
                accountUpdateService,
                managementAccountLockService
        );
    }

    @Test
    void should_revoke_all_admin_roles_when_management_is_disabled() {
        AccountRole firstAdminRole = buildAdminRole(ADMIN_ACCOUNT_ID, ADMIN_EMAIL);
        AccountRole secondAdminRole = buildAdminRole(OTHER_ADMIN_ACCOUNT_ID, OTHER_ADMIN_EMAIL);
        genericJinearProperties.setManagementEnabled(Boolean.FALSE);
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of(firstAdminRole, secondAdminRole));

        managementAccountOperationService.syncAdminAccount();

        InOrder inOrder = Mockito.inOrder(managementAccountLockService, accountRoleService);
        inOrder.verify(managementAccountLockService).lockForManagementAccountRoleSync();
        inOrder.verify(accountRoleService).retrieveAllWithRole(RoleType.ADMIN);
        inOrder.verify(accountRoleService).retainRole(firstAdminRole);
        inOrder.verify(accountRoleService).retainRole(secondAdminRole);
        inOrder.verify(managementAccountLockService).unlockForManagementAccountRoleSync();
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(accountRetrieveService, accountInitializeService, accountPasswordService, accountUpdateService);
    }

    @Test
    void should_retrieve_ids_of_accounts_with_the_admin_role() {
        AccountRole firstAdminRole = buildAdminRole(ADMIN_ACCOUNT_ID, ADMIN_EMAIL);
        AccountRole secondAdminRole = buildAdminRole(OTHER_ADMIN_ACCOUNT_ID, OTHER_ADMIN_EMAIL);
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of(firstAdminRole, secondAdminRole));

        Set<String> adminAccountIds = managementAccountOperationService.retrieveAdminAccountIds();

        assertThat(adminAccountIds).containsExactlyInAnyOrder(ADMIN_ACCOUNT_ID, OTHER_ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_skip_sync_when_admin_password_is_not_configured() {
        AccountRole adminRole = buildAdminRole(OTHER_ADMIN_ACCOUNT_ID, OTHER_ADMIN_EMAIL);
        genericJinearProperties.setManagementEnabled(Boolean.TRUE);
        genericJinearProperties.setAdminEmail(ADMIN_EMAIL);
        genericJinearProperties.setAdminPassword(" ");
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of(adminRole));

        managementAccountOperationService.syncAdminAccount();

        verify(accountRoleService, never()).retainRole(any(AccountRole.class));
        verify(managementAccountLockService).unlockForManagementAccountRoleSync();
        verifyNoInteractions(accountRetrieveService, accountInitializeService, accountPasswordService, accountUpdateService);
    }

    @Test
    void should_keep_configured_admin_and_revoke_other_admins() {
        AccountRole configuredAdminRole = buildAdminRole(ADMIN_ACCOUNT_ID, "ADMIN@jinear.test");
        AccountRole otherAdminRole = buildAdminRole(OTHER_ADMIN_ACCOUNT_ID, OTHER_ADMIN_EMAIL);
        enableManagement();
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of(configuredAdminRole, otherAdminRole));

        managementAccountOperationService.syncAdminAccount();

        verify(accountRoleService).retainRole(otherAdminRole);
        verify(accountRoleService, never()).retainRole(configuredAdminRole);
        verify(accountRoleService, never()).assignRoleToAccount(anyString(), any(RoleType.class));
        verifyNoInteractions(accountRetrieveService, accountInitializeService);
        verifyAdminPasswordUpdatedAndEmailConfirmed(ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_keep_admin_account_when_configured_admin_email_has_capital_letters_and_spaces() {
        AccountRole configuredAdminRole = buildAdminRole(ADMIN_ACCOUNT_ID, " Admin@jinear.test");
        enableManagement();
        genericJinearProperties.setAdminEmail("  ADMIN@Jinear.test ");
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of(configuredAdminRole));

        managementAccountOperationService.syncAdminAccount();

        verify(accountRoleService, never()).retainRole(configuredAdminRole);
        verify(accountRoleService, never()).assignRoleToAccount(anyString(), any(RoleType.class));
        verifyNoInteractions(accountRetrieveService, accountInitializeService);
        verifyAdminPasswordUpdatedAndEmailConfirmed(ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_look_up_and_create_admin_account_with_normalized_configured_admin_email() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ADMIN_ACCOUNT_ID);
        enableManagement();
        genericJinearProperties.setAdminEmail("  ADMIN@Jinear.test ");
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of());
        when(accountRetrieveService.retrieveByEmailOptional(ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(accountInitializeService.initializeAccount(any(AccountInitializeVo.class))).thenReturn(accountDto);

        managementAccountOperationService.syncAdminAccount();

        ArgumentCaptor<AccountInitializeVo> initializeCaptor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        verify(accountRetrieveService).retrieveByEmailOptional(ADMIN_EMAIL);
        verify(accountInitializeService).initializeAccount(initializeCaptor.capture());
        assertThat(initializeCaptor.getValue().getEmail()).isEqualTo(ADMIN_EMAIL);
    }

    @Test
    void should_promote_existing_account_when_no_account_has_admin_role() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ADMIN_ACCOUNT_ID);
        enableManagement();
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of());
        when(accountRetrieveService.retrieveByEmailOptional(ADMIN_EMAIL)).thenReturn(Optional.of(accountDto));

        managementAccountOperationService.syncAdminAccount();

        verify(accountRoleService).assignRoleToAccount(ADMIN_ACCOUNT_ID, RoleType.ADMIN);
        verifyNoInteractions(accountInitializeService);
        verifyAdminPasswordUpdatedAndEmailConfirmed(ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_create_confirmed_admin_account_when_no_account_has_admin_email() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ADMIN_ACCOUNT_ID);
        enableManagement();
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenReturn(List.of());
        when(accountRetrieveService.retrieveByEmailOptional(ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(accountInitializeService.initializeAccount(any(AccountInitializeVo.class))).thenReturn(accountDto);

        managementAccountOperationService.syncAdminAccount();

        ArgumentCaptor<AccountInitializeVo> initializeCaptor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        verify(accountInitializeService).initializeAccount(initializeCaptor.capture());
        AccountInitializeVo accountInitializeVo = initializeCaptor.getValue();
        assertThat(accountInitializeVo.getEmail()).isEqualTo(ADMIN_EMAIL);
        assertThat(accountInitializeVo.getPassword()).isEqualTo(ADMIN_PASSWORD);
        assertThat(accountInitializeVo.getEmailConfirmed()).isTrue();
        verify(accountRoleService).assignRoleToAccount(ADMIN_ACCOUNT_ID, RoleType.ADMIN);
        verifyAdminPasswordUpdatedAndEmailConfirmed(ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_unlock_when_sync_fails() {
        enableManagement();
        when(accountRoleService.retrieveAllWithRole(RoleType.ADMIN)).thenThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> managementAccountOperationService.syncAdminAccount())
                .isInstanceOf(IllegalStateException.class);

        verify(managementAccountLockService).unlockForManagementAccountRoleSync();
    }

    private void verifyAdminPasswordUpdatedAndEmailConfirmed(String adminAccountId) {
        ArgumentCaptor<AccountPasswordVo> passwordCaptor = ArgumentCaptor.forClass(AccountPasswordVo.class);
        InOrder inOrder = Mockito.inOrder(accountPasswordService, accountUpdateService, managementAccountLockService);
        inOrder.verify(accountPasswordService).updateAccountPassword(passwordCaptor.capture());
        inOrder.verify(accountUpdateService).updateEmailConfirmed(adminAccountId, Boolean.TRUE);
        inOrder.verify(managementAccountLockService).unlockForManagementAccountRoleSync();
        AccountPasswordVo accountPasswordVo = passwordCaptor.getValue();
        assertThat(accountPasswordVo.getAccountId()).isEqualTo(adminAccountId);
        assertThat(accountPasswordVo.getClearText()).isEqualTo(ADMIN_PASSWORD);
        assertThat(accountPasswordVo.getAutoGenerated()).isFalse();
        assertThat(accountPasswordVo.getChangeRequired()).isFalse();
    }

    private void enableManagement() {
        genericJinearProperties.setManagementEnabled(Boolean.TRUE);
        genericJinearProperties.setAdminEmail(ADMIN_EMAIL);
        genericJinearProperties.setAdminPassword(ADMIN_PASSWORD);
    }

    private AccountRole buildAdminRole(String accountId, String email) {
        Account account = new Account();
        account.setAccountId(accountId);
        account.setEmail(email);
        AccountRole accountRole = new AccountRole();
        accountRole.setAccountId(accountId);
        accountRole.setRole(RoleType.ADMIN);
        accountRole.setAccount(account);
        return accountRole;
    }
}
