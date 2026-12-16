package co.jinear.core.manager.oauth.provider;

import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.oauth.OauthClientDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.oauth.OauthClientListingResponse;
import co.jinear.core.service.oauth.provider.OauthClientService;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.service.oauth.provider.OauthRefreshTokenService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OauthAdminManager {

    private static final int PAGE_SIZE = 100;

    private final OauthClientService oauthClientService;
    private final OauthConnectionService oauthConnectionService;
    private final OauthRefreshTokenService oauthRefreshTokenService;

    public OauthClientListingResponse listClients(int page) {
        Page<OauthClientDto> clients = oauthClientService.listClients(PageRequest.of(page, PAGE_SIZE));
        OauthClientListingResponse response = new OauthClientListingResponse();
        response.setOauthClientDtoPage(new PageDto<>(clients));
        return response;
    }

    @Transactional
    public BaseResponse revokeClient(String clientId) {
        oauthClientService.revokeClient(clientId);
        revokeConnectionsOfClient(clientId);
        return new BaseResponse();
    }

    private void revokeConnectionsOfClient(String clientId) {
        List<String> connectionIds = oauthConnectionService.retrieveActiveConnectionIdsOfClient(clientId);
        log.info("[OAUTH] Revoking connections of revoked client. clientId: {}, connectionCount: {}", clientId, connectionIds.size());
        connectionIds.forEach(this::revokeConnection);
    }

    private void revokeConnection(String oauthConnectionId) {
        oauthRefreshTokenService.revokeAllForConnection(oauthConnectionId);
        oauthConnectionService.revoke(oauthConnectionId);
    }
}
