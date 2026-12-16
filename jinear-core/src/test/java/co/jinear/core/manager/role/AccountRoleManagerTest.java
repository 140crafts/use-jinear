package co.jinear.core.manager.role;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.security.core.GrantedAuthority;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountRoleManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AccountRoleService accountRoleService;

    private AccountRoleManager accountRoleManager;

    @BeforeEach
    void setUp() {
        accountRoleManager = new AccountRoleManager(
                sessionInfoService,
                accountRoleService
        );
    }

    @Test
    void should_replace_session_roles_with_roles_from_database() {
        Collection<GrantedAuthority> grantedAuthorities = new ArrayList<>(RoleType.ADMIN.getGrantedAuthorities());
        List<GrantedAuthority> expectedAuthorities = grantedAuthorities.stream().toList();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(grantedAuthorities);

        accountRoleManager.refreshCurrentAccountRoles();

        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRoleService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountRoleService).retrieveAccountAuthorities(ACCOUNT_ID);
        inOrder.verify(sessionInfoService).updateCurrentAccountRoles(expectedAuthorities);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_there_is_no_current_account() {
        when(sessionInfoService.currentAccountId()).thenThrow(new BusinessException());

        assertThatThrownBy(() -> accountRoleManager.refreshCurrentAccountRoles())
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountRoleService);
    }
}
