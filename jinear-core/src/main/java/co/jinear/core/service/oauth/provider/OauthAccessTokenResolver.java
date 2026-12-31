package co.jinear.core.service.oauth.provider;

import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.agent.AgentRetrieveService;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.system.agent.AgentTokenHelper;
import co.jinear.core.system.oauth.OauthTokenHelper;
import co.jinear.core.system.util.DateHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Slf4j
@Service
@RequiredArgsConstructor
public class OauthAccessTokenResolver {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final int TOUCH_STALE_MINUTES = 5;

    private final OauthTokenHelper oauthTokenHelper;
    private final OauthConnectionService oauthConnectionService;
    private final AccountRetrieveService accountRetrieveService;
    private final AgentTokenHelper agentTokenHelper;
    private final AgentRetrieveService agentRetrieveService;

    public Optional<OauthAccessTokenVo> currentAccessToken() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getDetails)
                .filter(OauthAccessTokenVo.class::isInstance)
                .map(OauthAccessTokenVo.class::cast);
    }

    public Optional<String> extractBearer(String authorizationHeader) {
        if (Objects.isNull(authorizationHeader) || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }
        String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? Optional.empty() : Optional.of(token);
    }

    private void touchIfStale(OauthConnectionDto connection) {
        Date lastUsedAt = connection.getLastUsedAt();
        if (Objects.isNull(lastUsedAt) || lastUsedAt.before(DateHelper.substractMinutes(DateHelper.now(), TOUCH_STALE_MINUTES))) {
            oauthConnectionService.touch(connection.getOauthConnectionId());
        }
    }

    public Optional<OauthAccessTokenVo> resolve(String token) {
        if (agentTokenHelper.isAgentToken(token)) {
            return resolveAgentToken(token);
        }
        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(token);
        if (parsed.isEmpty()) {
            return Optional.empty();
        }
        OauthAccessTokenVo vo = parsed.get();
        Optional<OauthConnectionDto> connection = oauthConnectionService.retrieveOptional(vo.getConnectionId());
        if (connection.isEmpty()) {
            log.info("[OAUTH] Token presented for a revoked or unknown connection: {}", vo.getConnectionId());
            return Optional.empty();
        }
        if (!accountRetrieveService.isAccountActive(vo.getAccountId())) {
            log.info("[OAUTH] Token presented for a deleted account. connectionId: {}", vo.getConnectionId());
            return Optional.empty();
        }
        vo.setSessionInfoId(connection.get().getSessionInfoId());
        touchIfStale(connection.get());
        return Optional.of(vo);
    }

    private Optional<OauthAccessTokenVo> resolveAgentToken(String token) {
        Optional<OauthConnectionDto> connection = agentRetrieveService.retrieveOauthConnectionIdWithHashedTokenOptional(agentTokenHelper.hash(token))
                .flatMap(oauthConnectionService::retrieveOptional)
                .filter(agentConnection -> accountRetrieveService.isAccountActive(agentConnection.getAccountId()));
        if (connection.isEmpty()) {
            log.info("[OAUTH] Agent token presented for a revoked, replaced or unknown agent.");
            return Optional.empty();
        }
        touchIfStale(connection.get());
        return Optional.of(agentAccessTokenOf(connection.get()));
    }

    private OauthAccessTokenVo agentAccessTokenOf(OauthConnectionDto connection) {
        OauthAccessTokenVo vo = new OauthAccessTokenVo();
        vo.setAccountId(connection.getAccountId());
        vo.setConnectionId(connection.getOauthConnectionId());
        vo.setClientId(connection.getClientId());
        vo.setSessionInfoId(connection.getSessionInfoId());
        vo.setScopes(new LinkedHashSet<>(connection.getGrantedScopes()));
        vo.setRoleType(RoleType.AGENT);
        return vo;
    }
}
