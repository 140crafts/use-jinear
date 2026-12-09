package co.jinear.core.converter.oauth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.oauth.OauthAuthorizationCodeDto;
import co.jinear.core.model.dto.oauth.OauthAuthorizationRequestDto;
import co.jinear.core.model.dto.oauth.OauthClientDto;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.dto.oauth.OauthConsentInfoDto;
import co.jinear.core.model.dto.oauth.OauthRefreshTokenDto;
import co.jinear.core.model.entity.oauth.OauthAuthorizationCode;
import co.jinear.core.model.entity.oauth.OauthAuthorizationRequest;
import co.jinear.core.model.entity.oauth.OauthClient;
import co.jinear.core.model.entity.oauth.OauthConnection;
import co.jinear.core.model.entity.oauth.OauthRefreshToken;
import co.jinear.core.model.enumtype.oauth.OauthClientRegistrationType;
import co.jinear.core.model.vo.oauth.OauthClientMetadataVo;
import co.jinear.core.service.oauth.provider.OauthScopeService;
import co.jinear.core.service.oauth.provider.RedirectUriMatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class OauthDtoConverterTest extends BaseTest {

    private static final Date CREATED_DATE = new Date(1_700_000_000_000L);
    private static final Date LAST_USED_AT = new Date(1_700_000_100_000L);
    private static final Date EXPIRES_AT = new Date(1_700_000_200_000L);

    @Mock
    private RedirectUriMatcher redirectUriMatcher;
    @Mock
    private OauthScopeService oauthScopeService;

    private OauthDtoConverter oauthDtoConverter;

    @BeforeEach
    void setUp() {
        oauthDtoConverter = new OauthDtoConverter(
                redirectUriMatcher,
                oauthScopeService
        );
    }

    @Test
    void should_convert_the_consent_info() {
        OauthAuthorizationRequestDto request = new OauthAuthorizationRequestDto();
        request.setOauthAuthorizationRequestId("request-1");
        request.setClientId("https://claude.ai/client.json");
        request.setRedirectUri("https://claude.ai/api/mcp/auth_callback");
        request.setScope("tasks:read notes:read");
        OauthClientMetadataVo client = new OauthClientMetadataVo();
        client.setClientName("Claude");
        client.setClientUri("https://claude.ai");
        client.setLogoUri("https://claude.ai/logo.png");
        client.setPolicyUri("https://claude.ai/policy");
        client.setTosUri("https://claude.ai/tos");
        List<String> registeredRedirects = List.of("https://claude.ai/api/mcp/auth_callback");
        when(redirectUriMatcher.allLoopback(registeredRedirects)).thenReturn(false);
        when(oauthScopeService.parse("tasks:read notes:read")).thenReturn(new LinkedHashSet<>(List.of("tasks:read", "notes:read")));

        OauthConsentInfoDto dto = oauthDtoConverter.convert(request, client, registeredRedirects);

        assertThat(dto.getRequestId()).isEqualTo("request-1");
        assertThat(dto.getClientDisplayHost()).isEqualTo("claude.ai");
        assertThat(dto.getClientName()).isEqualTo("Claude");
        assertThat(dto.getClientUri()).isEqualTo("https://claude.ai");
        assertThat(dto.getLogoUri()).isEqualTo("https://claude.ai/logo.png");
        assertThat(dto.getPolicyUri()).isEqualTo("https://claude.ai/policy");
        assertThat(dto.getTosUri()).isEqualTo("https://claude.ai/tos");
        assertThat(dto.getRedirectHost()).isEqualTo("claude.ai");
        assertThat(dto.getLoopbackOnly()).isFalse();
        assertThat(dto.getRequestedScopes()).containsExactly("tasks:read", "notes:read");
    }

    @Test
    void should_show_a_registered_client_id_and_a_loopback_redirect_as_they_are() {
        OauthAuthorizationRequestDto request = new OauthAuthorizationRequestDto();
        request.setClientId("01hs0000000000000000000000");
        request.setRedirectUri("http://127.0.0.1:51763/callback");
        request.setScope("");
        OauthClientMetadataVo client = new OauthClientMetadataVo();
        List<String> registeredRedirects = List.of("http://127.0.0.1/callback");
        when(redirectUriMatcher.allLoopback(registeredRedirects)).thenReturn(true);
        when(oauthScopeService.parse("")).thenReturn(new LinkedHashSet<>());

        OauthConsentInfoDto dto = oauthDtoConverter.convert(request, client, registeredRedirects);

        assertThat(dto.getClientDisplayHost()).isEqualTo("01hs0000000000000000000000");
        assertThat(dto.getRedirectHost()).isEqualTo("127.0.0.1");
        assertThat(dto.getLoopbackOnly()).isTrue();
        assertThat(dto.getRequestedScopes()).isEmpty();
    }

    @Test
    void should_fall_back_to_the_raw_redirect_when_it_has_no_host() {
        OauthAuthorizationRequestDto request = new OauthAuthorizationRequestDto();
        request.setClientId("client-1");
        request.setRedirectUri("not a uri");
        OauthClientMetadataVo client = new OauthClientMetadataVo();
        List<String> registeredRedirects = List.of();
        when(redirectUriMatcher.allLoopback(registeredRedirects)).thenReturn(false);
        when(oauthScopeService.parse(null)).thenReturn(new LinkedHashSet<>());

        OauthConsentInfoDto dto = oauthDtoConverter.convert(request, client, registeredRedirects);

        assertThat(dto.getRedirectHost()).isEqualTo("not a uri");
    }

    @Test
    void should_convert_a_connection() {
        OauthConnection connection = new OauthConnection();
        connection.setOauthConnectionId("connection-1");
        connection.setAccountId("account-1");
        connection.setClientId("https://claude.ai/client.json");
        connection.setClientName("Claude");
        connection.setSessionInfoId("session-1");
        connection.setGrantedScopes("tasks:read  tasks:write");
        connection.setCreatedDate(CREATED_DATE);
        connection.setLastUsedAt(LAST_USED_AT);

        OauthConnectionDto dto = oauthDtoConverter.convert(connection, 12L);

        assertThat(dto.getOauthConnectionId()).isEqualTo("connection-1");
        assertThat(dto.getAccountId()).isEqualTo("account-1");
        assertThat(dto.getClientId()).isEqualTo("https://claude.ai/client.json");
        assertThat(dto.getClientName()).isEqualTo("Claude");
        assertThat(dto.getClientDisplayHost()).isEqualTo("claude.ai");
        assertThat(dto.getSessionInfoId()).isEqualTo("session-1");
        assertThat(dto.getGrantedScopes()).containsExactly("tasks:read", "tasks:write");
        assertThat(dto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(dto.getLastUsedAt()).isEqualTo(LAST_USED_AT);
        assertThat(dto.getCallCountLast30Days()).isEqualTo(12L);
    }

    @Test
    void should_convert_a_connection_without_scopes_and_with_a_plain_client_id() {
        OauthConnection connection = new OauthConnection();
        connection.setClientId("client-1");
        connection.setGrantedScopes(" ");

        OauthConnectionDto dto = oauthDtoConverter.convert(connection, null);

        assertThat(dto.getClientDisplayHost()).isEqualTo("client-1");
        assertThat(dto.getGrantedScopes()).isEmpty();
        assertThat(dto.getCallCountLast30Days()).isNull();
    }

    @Test
    void should_convert_an_authorization_code() {
        OauthAuthorizationCode code = new OauthAuthorizationCode();
        code.setOauthAuthorizationCodeId("code-1");
        code.setAccountId("account-1");
        code.setClientId("client-1");
        code.setOauthConnectionId("connection-1");
        code.setRedirectUri("https://claude.ai/cb");
        code.setScope("tasks:read");
        code.setCodeChallenge("challenge");
        code.setCodeChallengeMethod("S256");
        code.setResource("https://api.jinear.test/mcp");
        code.setExpiresAt(EXPIRES_AT);

        OauthAuthorizationCodeDto dto = oauthDtoConverter.convert(code);

        assertThat(dto.getOauthAuthorizationCodeId()).isEqualTo("code-1");
        assertThat(dto.getAccountId()).isEqualTo("account-1");
        assertThat(dto.getClientId()).isEqualTo("client-1");
        assertThat(dto.getOauthConnectionId()).isEqualTo("connection-1");
        assertThat(dto.getRedirectUri()).isEqualTo("https://claude.ai/cb");
        assertThat(dto.getScope()).isEqualTo("tasks:read");
        assertThat(dto.getCodeChallenge()).isEqualTo("challenge");
        assertThat(dto.getCodeChallengeMethod()).isEqualTo("S256");
        assertThat(dto.getResource()).isEqualTo("https://api.jinear.test/mcp");
        assertThat(dto.getExpiresAt()).isEqualTo(EXPIRES_AT);
    }

    @Test
    void should_convert_a_refresh_token_without_its_secret() {
        OauthRefreshToken token = new OauthRefreshToken();
        token.setOauthRefreshTokenId("token-1");
        token.setOauthConnectionId("connection-1");
        token.setHashedToken("hashed");
        token.setExpiresAt(EXPIRES_AT);

        OauthRefreshTokenDto dto = oauthDtoConverter.convert(token);

        assertThat(dto.getOauthRefreshTokenId()).isEqualTo("token-1");
        assertThat(dto.getOauthConnectionId()).isEqualTo("connection-1");
        assertThat(dto.getExpiresAt()).isEqualTo(EXPIRES_AT);
    }

    @Test
    void should_convert_an_authorization_request() {
        OauthAuthorizationRequest request = new OauthAuthorizationRequest();
        request.setOauthAuthorizationRequestId("request-1");
        request.setClientId("client-1");
        request.setRedirectUri("https://claude.ai/cb");
        request.setScope("tasks:read");
        request.setState("state-1");
        request.setCodeChallenge("challenge");
        request.setCodeChallengeMethod("S256");
        request.setResource("https://api.jinear.test/mcp");
        request.setExpiresAt(EXPIRES_AT);

        OauthAuthorizationRequestDto dto = oauthDtoConverter.convertRequest(request);

        assertThat(dto.getOauthAuthorizationRequestId()).isEqualTo("request-1");
        assertThat(dto.getClientId()).isEqualTo("client-1");
        assertThat(dto.getRedirectUri()).isEqualTo("https://claude.ai/cb");
        assertThat(dto.getScope()).isEqualTo("tasks:read");
        assertThat(dto.getState()).isEqualTo("state-1");
        assertThat(dto.getCodeChallenge()).isEqualTo("challenge");
        assertThat(dto.getCodeChallengeMethod()).isEqualTo("S256");
        assertThat(dto.getResource()).isEqualTo("https://api.jinear.test/mcp");
        assertThat(dto.getExpiresAt()).isEqualTo(EXPIRES_AT);
    }

    @Test
    void should_convert_a_client_and_split_its_redirect_uris() {
        OauthClient client = new OauthClient();
        client.setClientId("client-1");
        client.setClientName("Claude");
        client.setClientUri("https://claude.ai");
        client.setLogoUri("https://claude.ai/logo.png");
        client.setRedirectUris("https://claude.ai/cb\n  http://localhost/cb \n\n");
        client.setRegistrationType(OauthClientRegistrationType.CIMD);
        client.setClientIdIssuedAt(CREATED_DATE);

        OauthClientDto dto = oauthDtoConverter.convert(client);

        assertThat(dto.getClientId()).isEqualTo("client-1");
        assertThat(dto.getClientName()).isEqualTo("Claude");
        assertThat(dto.getClientUri()).isEqualTo("https://claude.ai");
        assertThat(dto.getLogoUri()).isEqualTo("https://claude.ai/logo.png");
        assertThat(dto.getRedirectUris()).containsExactly("https://claude.ai/cb", "http://localhost/cb");
        assertThat(dto.getRegistrationType()).isEqualTo(OauthClientRegistrationType.CIMD);
        assertThat(dto.getClientIdIssuedAt()).isEqualTo(CREATED_DATE);
    }

    @Test
    void should_convert_a_client_without_redirect_uris() {
        OauthClient client = new OauthClient();
        client.setClientId("client-1");

        OauthClientDto dto = oauthDtoConverter.convert(client);

        assertThat(dto.getRedirectUris()).isEmpty();
    }
}
