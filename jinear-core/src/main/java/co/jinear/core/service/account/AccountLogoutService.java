package co.jinear.core.service.account;

import co.jinear.core.manager.auth.AuthCookieManager;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.service.session.SessionEndService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountLogoutService {

    private final AuthCookieManager authCookieManager;

    private final SessionEndService sessionEndService;

    public void logout(String currentAccountId, String currentAccountSessionId, HttpServletRequest request, HttpServletResponse response) {
        log.info("Logout has started. currentAccountId: {}, currentAccountSessionId: {}", currentAccountId, currentAccountSessionId);
        endSession(currentAccountId, currentAccountSessionId);
        authCookieManager.invalidateAuthCookie(response);
        logout(request);
    }

    private void endSession(String currentAccountId, String currentAccountSessionId) {
        try {
            sessionEndService.endSession(currentAccountId, currentAccountSessionId, SessionEndReason.LOGOUT);
        } catch (Exception e) {
            log.error("End session failed.", e);
        }
    }

    private void logout(HttpServletRequest request) {
        try {
            request.logout();
        } catch (Exception e) {
            log.error("Logout failed.", e);
        }
    }
}
