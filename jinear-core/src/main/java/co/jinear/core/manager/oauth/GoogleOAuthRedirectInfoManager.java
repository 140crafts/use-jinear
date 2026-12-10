package co.jinear.core.manager.oauth;

import co.jinear.core.manager.auth.AuthCookieManager;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.oauth.RetrieveMobileLoginRedirectInfoRequest;
import co.jinear.core.model.response.auth.AuthRedirectInfoResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.google.GoogleRedirectInfoService;
import co.jinear.core.service.management.InstanceFlagService;
import co.jinear.core.system.RandomHelper;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleOAuthRedirectInfoManager {

    private final GoogleRedirectInfoService googleRedirectInfoService;
    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final InstanceFlagService instanceFlagService;
    private final AuthCookieManager authCookieManager;

    public AuthRedirectInfoResponse retrieveLoginRedirectUrl(HttpServletResponse response) {
        instanceFlagService.validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_GOOGLE, Boolean.TRUE);
        log.info("Retrieve login redirect url has started.");
        String stateToken = generateStateTokenAndAddStateCookie(response);
        String redirectUrl = googleRedirectInfoService.retrieveLoginUrl(stateToken);
        return new AuthRedirectInfoResponse(redirectUrl);
    }

    public AuthRedirectInfoResponse retrieveMobileLoginRedirectUrl(RetrieveMobileLoginRedirectInfoRequest retrieveMobileLoginRedirectInfoRequest) {
        instanceFlagService.validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_GOOGLE, Boolean.TRUE);
        log.info("Retrieve mobile login redirect url has started.");
        String redirectUrl = googleRedirectInfoService.retrieveMobileLoginUrl(retrieveMobileLoginRedirectInfoRequest.getCsrf());
        return new AuthRedirectInfoResponse(redirectUrl);
    }

    public AuthRedirectInfoResponse retrieveAttachMailUrl(String workspaceId, HttpServletResponse response) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve mail attach redirect url has started. workspaceId: {}, accountId: {}", workspaceId, accountId);
        String stateToken = generateStateTokenAndAddStateCookie(response);
        String redirectUrl = googleRedirectInfoService.retrieveAttachMailUrl(workspaceId, stateToken);
        return new AuthRedirectInfoResponse(redirectUrl);
    }

    public AuthRedirectInfoResponse retrieveAttachCalendarUrl(String workspaceId, HttpServletResponse response) {
        instanceFlagService.validateFlagValueMatches(InstanceFlagType.ATTACH_GOOGLE_CALENDAR, Boolean.TRUE);
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve calendar attach redirect url has started. workspaceId: {}, accountId: {}", workspaceId, accountId);
        String stateToken = generateStateTokenAndAddStateCookie(response);
        String redirectUrl = googleRedirectInfoService.retrieveAttachCalendarUrl(workspaceId, stateToken);
        return new AuthRedirectInfoResponse(redirectUrl);
    }

    private String generateStateTokenAndAddStateCookie(HttpServletResponse response) {
        String stateToken = RandomHelper.generateUrlSafeToken();
        authCookieManager.addGoogleOAuthStateCookie(stateToken, response);
        return stateToken;
    }
}
