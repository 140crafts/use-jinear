package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.auth.AuthCookieManager;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.service.session.SessionEndService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class AccountLogoutServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_INFO_ID = "session-info-1";

    @Mock
    private AuthCookieManager authCookieManager;
    @Mock
    private SessionEndService sessionEndService;
    @Mock
    private HttpServletRequest httpServletRequest;
    @Mock
    private HttpServletResponse httpServletResponse;

    private AccountLogoutService accountLogoutService;

    @BeforeEach
    void setUp() {
        accountLogoutService = new AccountLogoutService(
                authCookieManager,
                sessionEndService
        );
    }

    @Test
    void should_end_session_then_invalidate_cookie_and_logout() throws Exception {
        accountLogoutService.logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse);

        InOrder inOrder = Mockito.inOrder(sessionEndService, authCookieManager, httpServletRequest);
        inOrder.verify(sessionEndService).endSession(ACCOUNT_ID, SESSION_INFO_ID, SessionEndReason.LOGOUT);
        inOrder.verify(authCookieManager).invalidateAuthCookie(httpServletResponse);
        inOrder.verify(httpServletRequest).logout();
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_invalidate_cookie_when_session_cannot_be_ended() throws Exception {
        doThrow(new RuntimeException("database down")).when(sessionEndService).endSession(ACCOUNT_ID, SESSION_INFO_ID, SessionEndReason.LOGOUT);

        accountLogoutService.logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse);

        verify(authCookieManager).invalidateAuthCookie(httpServletResponse);
        verify(httpServletRequest).logout();
    }

    @Test
    void should_not_throw_exception_when_servlet_logout_fails() throws Exception {
        doThrow(new ServletException("logout failed")).when(httpServletRequest).logout();

        assertThatCode(() -> accountLogoutService.logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse))
                .doesNotThrowAnyException();

        verify(authCookieManager).invalidateAuthCookie(httpServletResponse);
    }
}
