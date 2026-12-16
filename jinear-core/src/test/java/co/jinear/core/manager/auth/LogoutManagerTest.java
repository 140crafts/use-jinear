package co.jinear.core.manager.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountLogoutService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LogoutManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_INFO_ID = "session-info-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AccountLogoutService accountLogoutService;
    @Mock
    private HttpServletRequest httpServletRequest;
    @Mock
    private HttpServletResponse httpServletResponse;

    private LogoutManager logoutManager;

    @BeforeEach
    void setUp() {
        logoutManager = new LogoutManager(
                sessionInfoService,
                accountLogoutService
        );
    }

    @Test
    void should_logout_current_account_session() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_INFO_ID);

        logoutManager.logout(httpServletRequest, httpServletResponse);

        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountLogoutService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(accountLogoutService).logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_there_is_no_current_account() {
        when(sessionInfoService.currentAccountId()).thenThrow(new BusinessException());

        assertThatThrownBy(() -> logoutManager.logout(httpServletRequest, httpServletResponse))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountLogoutService);
    }
}
