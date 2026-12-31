package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.agent.AgentRetrieveService;
import co.jinear.core.system.agent.AgentTokenHelper;
import co.jinear.core.system.oauth.OauthTokenHelper;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthAccessTokenResolverTest extends BaseTest {

    private static final String TOKEN = "token";
    private static final String CONNECTION_ID = "connection-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_INFO_ID = "session-1";
    private static final String AGENT_TOKEN = "jna_agent-token";
    private static final String AGENT_CLIENT_ID = "jinear-agent";

    @Mock
    private OauthTokenHelper oauthTokenHelper;
    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AgentRetrieveService agentRetrieveService;

    private final AgentTokenHelper agentTokenHelper = new AgentTokenHelper();

    private OauthAccessTokenResolver oauthAccessTokenResolver;

    @BeforeEach
    void setUp() {
        oauthAccessTokenResolver = new OauthAccessTokenResolver(
                oauthTokenHelper,
                oauthConnectionService,
                accountRetrieveService,
                agentTokenHelper,
                agentRetrieveService
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_read_a_bearer_header() {
        Optional<String> token = oauthAccessTokenResolver.extractBearer("Bearer abc");

        assertThat(token).contains("abc");
    }

    @Test
    void should_trim_the_token_of_a_bearer_header() {
        Optional<String> token = oauthAccessTokenResolver.extractBearer("Bearer   abc  ");

        assertThat(token).contains("abc");
    }

    @Test
    void should_ignore_anything_that_is_not_a_bearer_header() {
        assertThat(oauthAccessTokenResolver.extractBearer(null)).isEmpty();
        assertThat(oauthAccessTokenResolver.extractBearer("Basic abc")).isEmpty();
        assertThat(oauthAccessTokenResolver.extractBearer("Bearer ")).isEmpty();
        assertThat(oauthAccessTokenResolver.extractBearer("bearer abc")).isEmpty();
    }

    @Test
    void should_resolve_a_live_connection_and_carry_its_session_id() {
        when(oauthTokenHelper.parseAccessToken(TOKEN)).thenReturn(Optional.of(parsedToken()));
        OauthConnectionDto connection = buildConnection();
        connection.setSessionInfoId(SESSION_INFO_ID);
        connection.setLastUsedAt(new Date());
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(TOKEN);

        assertThat(resolved).isPresent();
        assertThat(resolved.get().getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(resolved.get().sessionInfoId()).isEqualTo(SESSION_INFO_ID);
    }

    @Test
    void should_refuse_a_token_whose_connection_was_revoked() {
        when(oauthTokenHelper.parseAccessToken(TOKEN)).thenReturn(Optional.of(parsedToken()));
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.empty());

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(TOKEN);

        assertThat(resolved).isEmpty();
        verify(oauthConnectionService, never()).touch(anyString());
    }

    @Test
    void should_refuse_a_token_of_a_deleted_account() {
        OauthConnectionDto connection = buildConnection();
        when(oauthTokenHelper.parseAccessToken(TOKEN)).thenReturn(Optional.of(parsedToken()));
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(false);

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(TOKEN);

        assertThat(resolved).isEmpty();
        verify(oauthConnectionService, never()).touch(anyString());
    }

    @Test
    void should_refuse_a_token_the_helper_cannot_parse() {
        when(oauthTokenHelper.parseAccessToken(TOKEN)).thenReturn(Optional.empty());

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(TOKEN);

        assertThat(resolved).isEmpty();
        verifyNoInteractions(oauthConnectionService);
    }

    @Test
    void should_not_refresh_last_used_when_it_is_recent() {
        when(oauthTokenHelper.parseAccessToken(TOKEN)).thenReturn(Optional.of(parsedToken()));
        OauthConnectionDto connection = buildConnection();
        connection.setLastUsedAt(new Date());
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);

        oauthAccessTokenResolver.resolve(TOKEN);

        verify(oauthConnectionService, never()).touch(anyString());
    }

    @Test
    void should_refresh_last_used_when_it_is_stale() {
        when(oauthTokenHelper.parseAccessToken(TOKEN)).thenReturn(Optional.of(parsedToken()));
        OauthConnectionDto connection = buildConnection();
        connection.setLastUsedAt(DateHelper.substractMinutes(DateHelper.now(), 6));
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);

        oauthAccessTokenResolver.resolve(TOKEN);

        verify(oauthConnectionService).touch(CONNECTION_ID);
    }

    @Test
    void should_refresh_last_used_when_the_connection_was_never_used() {
        when(oauthTokenHelper.parseAccessToken(TOKEN)).thenReturn(Optional.of(parsedToken()));
        OauthConnectionDto connection = buildConnection();
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);

        oauthAccessTokenResolver.resolve(TOKEN);

        verify(oauthConnectionService).touch(CONNECTION_ID);
    }

    @Test
    void should_resolve_an_agent_token_to_the_connection_of_the_agent() {
        OauthConnectionDto connection = buildAgentConnection();
        when(agentRetrieveService.retrieveOauthConnectionIdWithHashedTokenOptional(agentTokenHelper.hash(AGENT_TOKEN)))
                .thenReturn(Optional.of(CONNECTION_ID));
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(AGENT_TOKEN);

        assertThat(resolved).isPresent();
        assertThat(resolved.get().getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(resolved.get().getConnectionId()).isEqualTo(CONNECTION_ID);
        assertThat(resolved.get().getClientId()).isEqualTo(AGENT_CLIENT_ID);
        assertThat(resolved.get().sessionInfoId()).isEqualTo(SESSION_INFO_ID);
        assertThat(resolved.get().getScopes()).containsExactly("workspace:read", "tasks:read");
        assertThat(resolved.get().getRoleType()).isEqualTo(RoleType.AGENT);
        verifyNoInteractions(oauthTokenHelper);
    }

    @Test
    void should_refuse_an_agent_token_that_no_active_agent_has() {
        when(agentRetrieveService.retrieveOauthConnectionIdWithHashedTokenOptional(agentTokenHelper.hash(AGENT_TOKEN)))
                .thenReturn(Optional.empty());

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(AGENT_TOKEN);

        assertThat(resolved).isEmpty();
        verifyNoInteractions(oauthConnectionService, oauthTokenHelper);
    }

    @Test
    void should_refuse_an_agent_token_whose_connection_was_revoked() {
        when(agentRetrieveService.retrieveOauthConnectionIdWithHashedTokenOptional(agentTokenHelper.hash(AGENT_TOKEN)))
                .thenReturn(Optional.of(CONNECTION_ID));
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.empty());

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(AGENT_TOKEN);

        assertThat(resolved).isEmpty();
    }

    @Test
    void should_refuse_an_agent_token_of_a_deleted_account() {
        when(agentRetrieveService.retrieveOauthConnectionIdWithHashedTokenOptional(agentTokenHelper.hash(AGENT_TOKEN)))
                .thenReturn(Optional.of(CONNECTION_ID));
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(buildAgentConnection()));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(false);

        Optional<OauthAccessTokenVo> resolved = oauthAccessTokenResolver.resolve(AGENT_TOKEN);

        assertThat(resolved).isEmpty();
        verify(oauthConnectionService, never()).touch(anyString());
    }

    @Test
    void should_return_the_access_token_carried_by_the_authentication() {
        OauthAccessTokenVo accessToken = parsedToken();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(ACCOUNT_ID, null);
        authentication.setDetails(accessToken);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        Optional<OauthAccessTokenVo> current = oauthAccessTokenResolver.currentAccessToken();

        assertThat(current).containsSame(accessToken);
    }

    @Test
    void should_return_nothing_when_there_is_no_authentication() {
        Optional<OauthAccessTokenVo> current = oauthAccessTokenResolver.currentAccessToken();

        assertThat(current).isEmpty();
    }

    @Test
    void should_return_nothing_when_the_authentication_is_a_session_login() {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(ACCOUNT_ID, null);
        authentication.setDetails("web-details");
        SecurityContextHolder.getContext().setAuthentication(authentication);

        Optional<OauthAccessTokenVo> current = oauthAccessTokenResolver.currentAccessToken();

        assertThat(current).isEmpty();
    }

    private OauthConnectionDto buildAgentConnection() {
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setOauthConnectionId(CONNECTION_ID);
        connection.setAccountId(ACCOUNT_ID);
        connection.setClientId(AGENT_CLIENT_ID);
        connection.setSessionInfoId(SESSION_INFO_ID);
        connection.setGrantedScopes(List.of("workspace:read", "tasks:read"));
        connection.setLastUsedAt(new Date());
        return connection;
    }

    private OauthConnectionDto buildConnection() {
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setOauthConnectionId(CONNECTION_ID);
        return connection;
    }

    private OauthAccessTokenVo parsedToken() {
        OauthAccessTokenVo accessToken = new OauthAccessTokenVo();
        accessToken.setAccountId(ACCOUNT_ID);
        accessToken.setConnectionId(CONNECTION_ID);
        accessToken.setClientId("https://claude.ai/client.json");
        accessToken.setScopes(Set.of("tasks:read"));
        return accessToken;
    }
}
