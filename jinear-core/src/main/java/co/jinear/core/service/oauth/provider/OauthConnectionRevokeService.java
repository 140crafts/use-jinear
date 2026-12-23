package co.jinear.core.service.oauth.provider;

import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OauthConnectionRevokeService {

    private final OauthConnectionService oauthConnectionService;
    private final OauthRefreshTokenService oauthRefreshTokenService;

    @Transactional
    public void revokeAllConnectionsOfAccount(String accountId) {
        List<String> oauthConnectionIds = oauthConnectionService.listForAccount(accountId).stream()
                .map(OauthConnectionDto::getOauthConnectionId)
                .toList();
        log.info("[OAUTH] Revoking all connections of account. accountId: {}, connectionCount: {}", accountId, oauthConnectionIds.size());
        oauthConnectionIds.forEach(this::revokeConnection);
    }

    private void revokeConnection(String oauthConnectionId) {
        oauthRefreshTokenService.revokeAllForConnection(oauthConnectionId);
        oauthConnectionService.revoke(oauthConnectionId);
    }
}
