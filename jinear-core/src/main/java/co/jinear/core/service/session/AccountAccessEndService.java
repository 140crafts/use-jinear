package co.jinear.core.service.session;

import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.service.oauth.provider.OauthConnectionRevokeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountAccessEndService {

    private final SessionEndService sessionEndService;
    private final OauthConnectionRevokeService oauthConnectionRevokeService;

    public void endAllBrowserSessionsAndConnections(String accountId, SessionEndReason endReason) {
        log.info("End all browser sessions and connections has started. accountId: {}, endReason: {}", accountId, endReason);
        sessionEndService.endAllBrowserSessions(accountId, endReason);
        oauthConnectionRevokeService.revokeAllConnectionsOfAccount(accountId);
    }
}
