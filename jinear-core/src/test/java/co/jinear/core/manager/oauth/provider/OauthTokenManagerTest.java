package co.jinear.core.manager.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthClientMetadataVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthAuthorizationCodeDto;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.dto.oauth.OauthRefreshTokenDto;
import co.jinear.core.model.entity.oauth.OauthClient;
import co.jinear.core.model.request.oauth.OauthClientRegistrationRequest;
import co.jinear.core.model.request.oauth.OauthRevokeRequest;
import co.jinear.core.model.request.oauth.OauthTokenRequest;
import co.jinear.core.model.response.oauth.OauthClientRegistrationResponse;
import co.jinear.core.model.response.oauth.OauthTokenResponse;
import co.jinear.core.model.vo.oauth.OauthClientMetadataVo;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.oauth.provider.OauthAuthorizationCodeService;
import co.jinear.core.service.oauth.provider.OauthClientService;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.service.oauth.provider.OauthRefreshTokenService;
import co.jinear.core.service.oauth.provider.OauthScopeService;
import co.jinear.core.service.oauth.provider.OauthTokenIssueService;
import co.jinear.core.validator.oauth.OauthEnabledValidator;
import co.jinear.core.validator.oauth.OauthTokenRequestValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthTokenManagerTest extends BaseTest {

    private static final String CODE = "code-id.secret";
    private static final String REFRESH_TOKEN = "token-id.secret";
    private static final String CONNECTION_ID = "connection-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String CLIENT_ID = "client-1";
    private static final String INVALID_GRANT = "oauth.error.invalid-grant";
    private static final String DISABLED = "oauth.error.disabled";

    @Mock
    private OauthAuthorizationCodeService oauthAuthorizationCodeService;
    @Mock
    private OauthRefreshTokenService oauthRefreshTokenService;
    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private OauthClientService oauthClientService;
    @Mock
    private OauthTokenIssueService oauthTokenIssueService;
    @Mock
    private OauthScopeService oauthScopeService;
    @Mock
    private OauthTokenRequestValidator oauthTokenRequestValidator;
    @Mock
    private OauthEnabledValidator oauthEnabledValidator;
    @Mock
    private OauthClientMetadataVoConverter oauthClientMetadataVoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private OauthTokenManager oauthTokenManager;

    @BeforeEach
    void setUp() {
        oauthTokenManager = new OauthTokenManager(
                oauthAuthorizationCodeService,
                oauthRefreshTokenService,
                oauthConnectionService,
                oauthClientService,
                oauthTokenIssueService,
                oauthScopeService,
                oauthTokenRequestValidator,
                oauthEnabledValidator,
                oauthClientMetadataVoConverter,
                accountRetrieveService
        );
    }

    @Test
    void should_exchange_an_authorization_code_for_tokens() {
        OauthTokenRequest request = buildCodeRequest();
        OauthAuthorizationCodeDto code = new OauthAuthorizationCodeDto();
        code.setOauthConnectionId(CONNECTION_ID);
        code.setScope("tasks:read");
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setAccountId(ACCOUNT_ID);
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read"));
        OauthTokenResponse tokenResponse = new OauthTokenResponse();
        when(oauthAuthorizationCodeService.redeem(CODE)).thenReturn(code);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(oauthScopeService.parse("tasks:read")).thenReturn(scopes);
        when(oauthTokenIssueService.issue(connection, scopes)).thenReturn(tokenResponse);

        OauthTokenResponse response = oauthTokenManager.token(request);

        assertThat(response).isSameAs(tokenResponse);
        InOrder inOrder = Mockito.inOrder(oauthEnabledValidator, oauthAuthorizationCodeService, oauthTokenRequestValidator, oauthConnectionService, oauthTokenIssueService);
        inOrder.verify(oauthEnabledValidator).validateOauthIsEnabled();
        inOrder.verify(oauthAuthorizationCodeService).redeem(CODE);
        inOrder.verify(oauthTokenRequestValidator).validateAuthorizationCodeGrant(request, code);
        inOrder.verify(oauthConnectionService).retrieveOptional(CONNECTION_ID);
        inOrder.verify(oauthTokenIssueService).issue(connection, scopes);
    }

    @Test
    void should_refuse_the_code_exchange_when_the_request_does_not_match_the_code() {
        OauthTokenRequest request = buildCodeRequest();
        OauthAuthorizationCodeDto code = new OauthAuthorizationCodeDto();
        when(oauthAuthorizationCodeService.redeem(CODE)).thenReturn(code);
        doThrow(new BusinessException(INVALID_GRANT)).when(oauthTokenRequestValidator).validateAuthorizationCodeGrant(request, code);

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(oauthConnectionService);
        verifyNoInteractions(oauthTokenIssueService);
    }

    @Test
    void should_refuse_the_code_exchange_when_the_connection_was_revoked() {
        OauthTokenRequest request = buildCodeRequest();
        OauthAuthorizationCodeDto code = new OauthAuthorizationCodeDto();
        code.setOauthConnectionId(CONNECTION_ID);
        when(oauthAuthorizationCodeService.redeem(CODE)).thenReturn(code);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(oauthTokenIssueService);
    }

    @Test
    void should_refuse_the_code_exchange_when_the_code_is_not_redeemable() {
        OauthTokenRequest request = buildCodeRequest();
        when(oauthAuthorizationCodeService.redeem(CODE)).thenThrow(new BusinessException(INVALID_GRANT));

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(oauthTokenRequestValidator);
    }

    @Test
    void should_rotate_the_refresh_token_and_issue_new_tokens() {
        OauthTokenRequest request = buildRefreshRequest("tasks:read");
        OauthRefreshTokenDto refreshToken = new OauthRefreshTokenDto();
        refreshToken.setOauthRefreshTokenId("token-id");
        refreshToken.setOauthConnectionId(CONNECTION_ID);
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setClientId(CLIENT_ID);
        connection.setAccountId(ACCOUNT_ID);
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);
        connection.setGrantedScopes(List.of("tasks:read", "tasks:write"));
        Set<String> effective = new LinkedHashSet<>(Set.of("tasks:read"));
        OauthTokenResponse tokenResponse = new OauthTokenResponse();
        OauthClient client = new OauthClient();
        when(oauthRefreshTokenService.redeem(REFRESH_TOKEN)).thenReturn(refreshToken);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(oauthClientService.retrieveOptional(CLIENT_ID)).thenReturn(Optional.of(client));
        when(oauthScopeService.negotiateRefreshScopes(connection.getGrantedScopes(), "tasks:read")).thenReturn(effective);
        when(oauthRefreshTokenService.rotate("token-id")).thenReturn("rotated.secret");
        when(oauthTokenIssueService.issue(connection, effective, "rotated.secret")).thenReturn(tokenResponse);

        OauthTokenResponse response = oauthTokenManager.token(request);

        assertThat(response).isSameAs(tokenResponse);
        InOrder inOrder = Mockito.inOrder(oauthRefreshTokenService, oauthConnectionService, oauthClientService, oauthTokenRequestValidator, oauthScopeService, oauthTokenIssueService);
        inOrder.verify(oauthRefreshTokenService).redeem(REFRESH_TOKEN);
        inOrder.verify(oauthConnectionService).retrieveOptional(CONNECTION_ID);
        inOrder.verify(oauthClientService).retrieveOptional(CLIENT_ID);
        inOrder.verify(oauthTokenRequestValidator).validateRefreshTokenGrant(request, connection);
        inOrder.verify(oauthScopeService).negotiateRefreshScopes(connection.getGrantedScopes(), "tasks:read");
        inOrder.verify(oauthRefreshTokenService).rotate("token-id");
        inOrder.verify(oauthTokenIssueService).issue(connection, effective, "rotated.secret");
    }

    @Test
    void should_refuse_the_code_exchange_and_the_refresh_of_a_deleted_account() {
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setAccountId(ACCOUNT_ID);
        connection.setClientId(CLIENT_ID);
        OauthAuthorizationCodeDto code = new OauthAuthorizationCodeDto();
        code.setOauthConnectionId(CONNECTION_ID);
        OauthRefreshTokenDto refreshToken = new OauthRefreshTokenDto();
        refreshToken.setOauthConnectionId(CONNECTION_ID);
        when(oauthAuthorizationCodeService.redeem(CODE)).thenReturn(code);
        when(oauthRefreshTokenService.redeem(REFRESH_TOKEN)).thenReturn(refreshToken);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(oauthClientService.retrieveOptional(CLIENT_ID)).thenReturn(Optional.of(new OauthClient()));
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(false);

        assertThatThrownBy(() -> oauthTokenManager.token(buildCodeRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        assertThatThrownBy(() -> oauthTokenManager.token(buildRefreshRequest(null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);

        verify(oauthRefreshTokenService, never()).rotate(any(String.class));
        verifyNoInteractions(oauthTokenIssueService);
    }

    @Test
    void should_refuse_a_refresh_for_a_revoked_connection() {
        OauthTokenRequest request = buildRefreshRequest(null);
        OauthRefreshTokenDto refreshToken = new OauthRefreshTokenDto();
        refreshToken.setOauthConnectionId(CONNECTION_ID);
        when(oauthRefreshTokenService.redeem(REFRESH_TOKEN)).thenReturn(refreshToken);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthRefreshTokenService, never()).rotate(any(String.class));
    }

    @Test
    void should_refuse_a_refresh_when_the_client_of_the_connection_was_revoked() {
        OauthTokenRequest request = buildRefreshRequest(null);
        OauthRefreshTokenDto refreshToken = new OauthRefreshTokenDto();
        refreshToken.setOauthConnectionId(CONNECTION_ID);
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setClientId(CLIENT_ID);
        when(oauthRefreshTokenService.redeem(REFRESH_TOKEN)).thenReturn(refreshToken);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(oauthClientService.retrieveOptional(CLIENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthRefreshTokenService, never()).rotate(any(String.class));
        verifyNoInteractions(oauthTokenIssueService);
    }

    @Test
    void should_not_rotate_the_refresh_token_when_it_belongs_to_another_client() {
        OauthTokenRequest request = buildRefreshRequest(null);
        OauthRefreshTokenDto refreshToken = new OauthRefreshTokenDto();
        refreshToken.setOauthConnectionId(CONNECTION_ID);
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setClientId(CLIENT_ID);
        connection.setAccountId(ACCOUNT_ID);
        OauthClient client = new OauthClient();
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);
        when(oauthRefreshTokenService.redeem(REFRESH_TOKEN)).thenReturn(refreshToken);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(oauthClientService.retrieveOptional(CLIENT_ID)).thenReturn(Optional.of(client));
        doThrow(new BusinessException(INVALID_GRANT)).when(oauthTokenRequestValidator).validateRefreshTokenGrant(request, connection);

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthRefreshTokenService, never()).rotate(any(String.class));
        verifyNoInteractions(oauthTokenIssueService);
    }

    @Test
    void should_not_rotate_the_refresh_token_when_the_scopes_are_refused() {
        OauthTokenRequest request = buildRefreshRequest("notes:read");
        OauthRefreshTokenDto refreshToken = new OauthRefreshTokenDto();
        refreshToken.setOauthConnectionId(CONNECTION_ID);
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setClientId(CLIENT_ID);
        connection.setAccountId(ACCOUNT_ID);
        connection.setGrantedScopes(List.of("tasks:read"));
        OauthClient client = new OauthClient();
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);
        when(oauthRefreshTokenService.redeem(REFRESH_TOKEN)).thenReturn(refreshToken);
        when(oauthConnectionService.retrieveOptional(CONNECTION_ID)).thenReturn(Optional.of(connection));
        when(oauthClientService.retrieveOptional(CLIENT_ID)).thenReturn(Optional.of(client));
        when(oauthScopeService.negotiateRefreshScopes(connection.getGrantedScopes(), "notes:read")).thenThrow(new BusinessException(INVALID_GRANT));

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthRefreshTokenService, never()).rotate(any(String.class));
        verifyNoInteractions(oauthTokenIssueService);
    }

    @Test
    void should_refuse_an_unsupported_grant_type() {
        OauthTokenRequest request = new OauthTokenRequest();
        request.setGrantType("password");

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(oauthAuthorizationCodeService);
        verifyNoInteractions(oauthRefreshTokenService);
    }

    @Test
    void should_refuse_a_missing_grant_type() {
        OauthTokenRequest request = new OauthTokenRequest();

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_refuse_a_token_request_when_the_authorization_server_is_off() {
        OauthTokenRequest request = buildCodeRequest();
        doThrow(new BusinessException(DISABLED)).when(oauthEnabledValidator).validateOauthIsEnabled();

        assertThatThrownBy(() -> oauthTokenManager.token(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(DISABLED);
        verifyNoInteractions(oauthAuthorizationCodeService);
    }

    @Test
    void should_register_a_client_and_answer_without_a_secret() {
        OauthClientRegistrationRequest request = new OauthClientRegistrationRequest();
        OauthClientMetadataVo metadata = new OauthClientMetadataVo();
        OauthClientMetadataVo registered = new OauthClientMetadataVo();
        registered.setClientId("client-1");
        registered.setClientName("Claude");
        registered.setRedirectUris(List.of("https://claude.ai/cb"));
        registered.setGrantTypes(List.of("authorization_code"));
        when(oauthClientMetadataVoConverter.map(request)).thenReturn(metadata);
        when(oauthClientService.registerDynamicClient(metadata)).thenReturn(registered);
        long before = System.currentTimeMillis() / 1000;

        OauthClientRegistrationResponse response = oauthTokenManager.register(request);

        assertThat(response.getClientId()).isEqualTo("client-1");
        assertThat(response.getClientName()).isEqualTo("Claude");
        assertThat(response.getRedirectUris()).containsExactly("https://claude.ai/cb");
        assertThat(response.getGrantTypes()).containsExactly("authorization_code");
        assertThat(response.getResponseTypes()).containsExactly("code");
        assertThat(response.getTokenEndpointAuthMethod()).isEqualTo("none");
        assertThat(response.getClientIdIssuedAt()).isBetween(before, before + 60);
    }

    @Test
    void should_refuse_a_registration_when_the_authorization_server_is_off() {
        OauthClientRegistrationRequest request = new OauthClientRegistrationRequest();
        doThrow(new BusinessException(DISABLED)).when(oauthEnabledValidator).validateOauthIsEnabled();

        assertThatThrownBy(() -> oauthTokenManager.register(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(DISABLED);
        verifyNoInteractions(oauthClientService);
    }

    @Test
    void should_revoke_the_connection_of_the_presented_token() {
        OauthRevokeRequest request = new OauthRevokeRequest();
        request.setToken(REFRESH_TOKEN);

        oauthTokenManager.revoke(request);

        verify(oauthRefreshTokenService).revokeConnectionByToken(REFRESH_TOKEN);
    }

    @Test
    void should_refuse_a_revocation_when_the_authorization_server_is_off() {
        OauthRevokeRequest request = new OauthRevokeRequest();
        request.setToken(REFRESH_TOKEN);
        doThrow(new BusinessException(DISABLED)).when(oauthEnabledValidator).validateOauthIsEnabled();

        assertThatThrownBy(() -> oauthTokenManager.revoke(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(DISABLED);
        verifyNoInteractions(oauthRefreshTokenService);
    }

    private OauthTokenRequest buildCodeRequest() {
        OauthTokenRequest request = new OauthTokenRequest();
        request.setGrantType("authorization_code");
        request.setCode(CODE);
        return request;
    }

    private OauthTokenRequest buildRefreshRequest(String scope) {
        OauthTokenRequest request = new OauthTokenRequest();
        request.setGrantType("refresh_token");
        request.setRefreshToken(REFRESH_TOKEN);
        request.setScope(scope);
        return request;
    }
}
