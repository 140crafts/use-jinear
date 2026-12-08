package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.auth.AuthCookieManager;
import co.jinear.core.service.notification.NotificationTargetOperationService;
import co.jinear.core.service.passive.PassiveService;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountLogoutServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_INFO_ID = "session-info-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private AuthCookieManager authCookieManager;
    @Mock
    private NotificationTargetOperationService notificationTargetOperationService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private HttpServletRequest httpServletRequest;
    @Mock
    private HttpServletResponse httpServletResponse;

    private AccountLogoutService accountLogoutService;

    @BeforeEach
    void setUp() {
        accountLogoutService = new AccountLogoutService(
                authCookieManager,
                notificationTargetOperationService,
                passiveService
        );
    }

    @Test
    void should_detach_notification_target_then_invalidate_cookie_and_logout() throws Exception {
        when(notificationTargetOperationService.removeNotificationTarget(SESSION_INFO_ID)).thenReturn(PASSIVE_ID);

        accountLogoutService.logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse);

        InOrder inOrder = Mockito.inOrder(notificationTargetOperationService, passiveService, authCookieManager, httpServletRequest);
        inOrder.verify(notificationTargetOperationService).removeNotificationTarget(SESSION_INFO_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
        inOrder.verify(authCookieManager).invalidateAuthCookie(httpServletResponse);
        inOrder.verify(httpServletRequest).logout();
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_invalidate_cookie_when_notification_target_cannot_be_detached() throws Exception {
        when(notificationTargetOperationService.removeNotificationTarget(SESSION_INFO_ID)).thenThrow(new RuntimeException("no target"));

        accountLogoutService.logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse);

        verifyNoInteractions(passiveService);
        verify(authCookieManager).invalidateAuthCookie(httpServletResponse);
        verify(httpServletRequest).logout();
    }

    @Test
    void should_not_throw_exception_when_servlet_logout_fails() throws Exception {
        when(notificationTargetOperationService.removeNotificationTarget(SESSION_INFO_ID)).thenReturn(PASSIVE_ID);
        doThrow(new ServletException("logout failed")).when(httpServletRequest).logout();

        assertThatCode(() -> accountLogoutService.logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse))
                .doesNotThrowAnyException();

        verify(authCookieManager).invalidateAuthCookie(httpServletResponse);
    }
}
