package co.jinear.core.controller.oauth.provider;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.oauth.OauthConsentRequest;
import co.jinear.core.model.response.oauth.OauthClientRegistrationResponse;
import co.jinear.core.model.response.oauth.OauthConnectionListingResponse;
import co.jinear.core.model.response.oauth.OauthConsentInfoResponse;
import co.jinear.core.model.response.oauth.OauthConsentResponse;
import co.jinear.core.model.response.oauth.OauthTokenResponse;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.system.oauth.OauthTokenHelper;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/oauth_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/oauth_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class OauthTokenControllerIT extends BaseIT {

    private static final String TOKEN_URL = "/v1/oauth/token";
    private static final String REGISTER_URL = "/v1/oauth/register";
    private static final String REVOKE_URL = "/v1/oauth/revoke";
    private static final String AUTHORIZE_URL = "/v1/oauth/authorize";
    private static final String CONSENT_INFO_URL = "/v1/oauth/authorize/info/{requestId}";
    private static final String CONSENT_URL = "/v1/oauth/authorize/consent";
    private static final String CONNECTION_URL = "/v1/oauth/connection/{oauthConnectionId}";
    private static final String MCP_URL = "/mcp";
    private static final String CONNECTION_LIST_URL = "/v1/oauth/connection/list";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String CLIENT_ID = "it-oauth-client-assistant";
    private static final String OTHER_CLIENT_ID = "it-oauth-client-desktop";
    private static final String REDIRECT_URI = "https://assistant.jinear.test/callback";
    private static final String RESOURCE = "https://api.jinear.test/mcp";
    private static final String CODE_VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String CODE_CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";
    private static final String PENDING_REQUEST_ID = "it-oauth-request-pending";
    private static final String PENDING_REQUEST_WITHOUT_OFFLINE_ACCESS_ID = "it-oauth-request-without-offline-access";
    private static final String MEMBER_CONNECTION_ID = "it-oauth-connection-member";
    private static final String MEMBER_REFRESH_TOKEN_ID = "it-oauth-refresh-member";
    private static final String MEMBER_REFRESH_TOKEN = "it-oauth-refresh-member.it-refresh-secret";
    private static final String EXPIRED_REFRESH_TOKEN = "it-oauth-refresh-member-expired.it-expired-refresh-secret";
    private static final String EXPIRED_AUTHORIZATION_CODE = "it-oauth-code-expired.it-code-secret";
    private static final String INVALID_GRANT = "invalid_grant";
    private static final String INVALID_REQUEST = "invalid_request";

    @Autowired
    private OauthTokenHelper oauthTokenHelper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void should_register_dynamic_client_and_ignore_unknown_members() {
        String request = """
                {"client_name":"Claude","redirect_uris":["https://claude.jinear.test/api/mcp/auth_callback"],
                 "grant_types":["authorization_code"],"token_endpoint_auth_method":"none",
                 "unknown_member":"ignored"}
                """;

        EntityExchangeResult<byte[]> result = restTestClient.post()
                .uri(REGISTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request.getBytes(StandardCharsets.UTF_8))
                .exchange()
                .expectBody(byte[].class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String body = new String(result.getResponseBody(), StandardCharsets.UTF_8);
        assertThat(body).doesNotContain("client_secret");
        OauthClientRegistrationResponse response = jsonMapper.readValue(body, OauthClientRegistrationResponse.class);
        assertThat(response.getClientId()).isNotBlank();
        assertThat(response.getClientIdIssuedAt()).isPositive();
        assertThat(response.getClientName()).isEqualTo("Claude");
        assertThat(response.getRedirectUris()).containsExactly("https://claude.jinear.test/api/mcp/auth_callback");
        assertThat(response.getGrantTypes()).containsExactly("authorization_code");
        assertThat(response.getResponseTypes()).containsExactly("code");
        assertThat(response.getTokenEndpointAuthMethod()).isEqualTo("none");
        Map<String, Object> storedClient = jdbcTemplate.queryForMap(
                "SELECT client_name, redirect_uris, grant_types, registration_type FROM oauth_client WHERE client_id = ?",
                response.getClientId());
        assertThat(storedClient)
                .containsEntry("client_name", "Claude")
                .containsEntry("redirect_uris", "https://claude.jinear.test/api/mcp/auth_callback")
                .containsEntry("grant_types", "authorization_code")
                .containsEntry("registration_type", 0);
    }

    @Test
    void should_register_dynamic_client_with_default_grant_types_when_none_are_requested() {
        String request = """
                {"client_name":"Desktop","redirect_uris":["http://127.0.0.1/callback"]}
                """;

        EntityExchangeResult<OauthClientRegistrationResponse> result = restTestClient.post()
                .uri(REGISTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request.getBytes(StandardCharsets.UTF_8))
                .exchange()
                .expectBody(OauthClientRegistrationResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getGrantTypes()).containsExactly("authorization_code", "refresh_token");
        assertThat(result.getResponseBody().getRedirectUris()).containsExactly("http://127.0.0.1/callback");
    }

    @Test
    void should_refuse_registration_without_redirect_uris() {
        String request = """
                {"client_name":"Claude"}
                """;

        EntityExchangeResult<String> result = postRegistration(request);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        Integer clientCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM oauth_client WHERE client_name = 'Claude'", Integer.class);
        assertThat(clientCount).isZero();
    }

    @Test
    void should_refuse_registration_with_plain_http_redirect_uri_on_a_public_host() {
        String request = """
                {"client_name":"Claude","redirect_uris":["http://claude.jinear.test/callback"]}
                """;

        EntityExchangeResult<String> result = postRegistration(request);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        Integer clientCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM oauth_client WHERE client_name = 'Claude'", Integer.class);
        assertThat(clientCount).isZero();
    }

    @Test
    void should_complete_authorization_code_flow_with_pkce_for_a_registered_client() {
        String registrationRequest = """
                {"client_name":"Claude","redirect_uris":["https://claude.jinear.test/api/mcp/auth_callback"]}
                """;
        OauthClientRegistrationResponse registration = restTestClient.post()
                .uri(REGISTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(registrationRequest.getBytes(StandardCharsets.UTF_8))
                .exchange()
                .expectBody(OauthClientRegistrationResponse.class)
                .returnResult()
                .getResponseBody();
        String registeredClientId = registration.getClientId();
        URI authorizeUri = UriComponentsBuilder.fromPath(AUTHORIZE_URL)
                .queryParam("response_type", "code")
                .queryParam("client_id", registeredClientId)
                .queryParam("redirect_uri", "https://claude.jinear.test/api/mcp/auth_callback")
                .queryParam("scope", "tasks:read offline_access")
                .queryParam("state", "flow-state")
                .queryParam("code_challenge", CODE_CHALLENGE)
                .queryParam("code_challenge_method", "S256")
                .queryParam("resource", RESOURCE)
                .encode()
                .build()
                .toUri();
        EntityExchangeResult<Void> authorizeResult = restTestClient.get()
                .uri(authorizeUri)
                .exchange()
                .expectBody(Void.class)
                .returnResult();
        URI consentScreenUri = authorizeResult.getResponseHeaders().getLocation();
        String requestId = UriComponentsBuilder.fromUri(consentScreenUri).build().getQueryParams().getFirst("request_id");
        EntityExchangeResult<OauthConsentInfoResponse> consentInfoResult = restTestClient.get()
                .uri(CONSENT_INFO_URL, requestId)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(OauthConsentInfoResponse.class)
                .returnResult();
        String redirectUrl = approveConsent(requestId);
        UriComponents clientRedirect = UriComponentsBuilder.fromUriString(redirectUrl).build();
        MultiValueMap<String, String> tokenForm = authorizationCodeForm(clientRedirect.getQueryParams().getFirst("code"));
        tokenForm.set("client_id", registeredClientId);
        tokenForm.set("redirect_uri", "https://claude.jinear.test/api/mcp/auth_callback");

        EntityExchangeResult<OauthTokenResponse> tokenResult = postToken(tokenForm, OauthTokenResponse.class);

        assertThat(authorizeResult.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(consentScreenUri.toString()).startsWith("https://app.jinear.test/oauth/consent?request_id=");
        assertThat(consentInfoResult.getResponseBody().getOauthConsentInfoDto().getClientName()).isEqualTo("Claude");
        assertThat(consentInfoResult.getResponseBody().getOauthConsentInfoDto().getRequestedScopes()).containsExactly("tasks:read", "offline_access");
        assertThat(clientRedirect.getHost()).isEqualTo("claude.jinear.test");
        assertThat(clientRedirect.getQueryParams().getFirst("state")).isEqualTo("flow-state");
        assertThat(tokenResult.getStatus()).isEqualTo(HttpStatus.OK);
        OauthTokenResponse tokenResponse = tokenResult.getResponseBody();
        assertThat(tokenResponse.getScope()).isEqualTo("tasks:read offline_access");
        assertThat(tokenResponse.getRefreshToken()).isNotBlank();
        Optional<OauthAccessTokenVo> accessToken = oauthTokenHelper.parseAccessToken(tokenResponse.getAccessToken());
        assertThat(accessToken).isPresent();
        assertThat(accessToken.get().getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(accessToken.get().getClientId()).isEqualTo(registeredClientId);
    }

    @Test
    void should_exchange_authorization_code_for_access_and_refresh_tokens() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);

        EntityExchangeResult<OauthTokenResponse> result = postToken(form, OauthTokenResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(result.getResponseHeaders().getPragma()).isEqualTo("no-cache");
        OauthTokenResponse response = result.getResponseBody();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(3600L);
        assertThat(response.getScope()).isEqualTo("tasks:read tasks:write offline_access");
        assertThat(response.getRefreshToken()).contains(".");
        Optional<OauthAccessTokenVo> accessToken = oauthTokenHelper.parseAccessToken(response.getAccessToken());
        assertThat(accessToken).isPresent();
        assertThat(accessToken.get().getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(accessToken.get().getClientId()).isEqualTo(CLIENT_ID);
        assertThat(accessToken.get().getConnectionId()).isEqualTo(MEMBER_CONNECTION_ID);
        assertThat(accessToken.get().getScopes()).containsExactly("tasks:read", "tasks:write", "offline_access");
        String refreshTokenId = response.getRefreshToken().substring(0, response.getRefreshToken().indexOf('.'));
        String refreshTokenConnectionId = jdbcTemplate.queryForObject(
                "SELECT oauth_connection_id FROM oauth_refresh_token WHERE oauth_refresh_token_id = ?", String.class, refreshTokenId);
        assertThat(refreshTokenConnectionId).isEqualTo(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_issue_no_refresh_token_without_offline_access() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_WITHOUT_OFFLINE_ACCESS_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);

        EntityExchangeResult<OauthTokenResponse> result = postToken(form, OauthTokenResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getScope()).isEqualTo("tasks:read");
        assertThat(result.getResponseBody().getAccessToken()).isNotBlank();
        assertThat(result.getResponseBody().getRefreshToken()).isNull();
    }

    @Test
    void should_refuse_code_exchange_when_code_verifier_is_wrong() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);
        form.set("code_verifier", "x".repeat(64));

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_reused_authorization_code() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);
        EntityExchangeResult<OauthTokenResponse> firstResult = postToken(form, OauthTokenResponse.class);

        EntityExchangeResult<String> secondResult = postToken(form, String.class);

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertRefused(secondResult);
    }

    @Test
    void should_refuse_code_exchange_when_redirect_uri_differs() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);
        form.set("redirect_uri", "https://assistant.jinear.test/other-callback");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_code_exchange_when_client_id_differs() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);
        form.set("client_id", "it-oauth-client-desktop");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_code_exchange_for_another_resource() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);
        form.set("resource", "https://someone-else.jinear.test/mcp");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_expired_authorization_code() {
        MultiValueMap<String, String> form = authorizationCodeForm(EXPIRED_AUTHORIZATION_CODE);

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_authorization_code_without_separator() {
        MultiValueMap<String, String> form = authorizationCodeForm("it-oauth-code-expired");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_rotate_refresh_token_and_mark_the_old_one_as_spent() {
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN);

        EntityExchangeResult<OauthTokenResponse> result = postToken(form, OauthTokenResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        OauthTokenResponse response = result.getResponseBody();
        assertThat(response.getScope()).isEqualTo("tasks:read tasks:write offline_access");
        assertThat(response.getRefreshToken()).isNotEqualTo(MEMBER_REFRESH_TOKEN);
        String rotatedTokenId = response.getRefreshToken().substring(0, response.getRefreshToken().indexOf('.'));
        Map<String, Object> spentToken = jdbcTemplate.queryForMap(
                "SELECT consumed_at, rotated_to FROM oauth_refresh_token WHERE oauth_refresh_token_id = ?", MEMBER_REFRESH_TOKEN_ID);
        assertThat(spentToken.get("consumed_at")).isNotNull();
        assertThat(spentToken.get("rotated_to")).isEqualTo(rotatedTokenId);
        Optional<OauthAccessTokenVo> accessToken = oauthTokenHelper.parseAccessToken(response.getAccessToken());
        assertThat(accessToken).isPresent();
        assertThat(accessToken.get().getConnectionId()).isEqualTo(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_narrow_scopes_on_refresh() {
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN);
        form.set("scope", "tasks:read");

        EntityExchangeResult<OauthTokenResponse> result = postToken(form, OauthTokenResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getScope()).isEqualTo("tasks:read");
    }

    @Test
    void should_refuse_widening_scopes_on_refresh() {
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN);
        form.set("scope", "tasks:read notes:read");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_refresh_for_another_resource() {
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN);
        form.set("resource", "https://someone-else.jinear.test/mcp");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_expired_refresh_token() {
        MultiValueMap<String, String> form = refreshTokenForm(EXPIRED_REFRESH_TOKEN);

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_revoke_connection_when_spent_refresh_token_is_reused() {
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN);
        OauthTokenResponse rotated = postToken(form, OauthTokenResponse.class).getResponseBody();

        EntityExchangeResult<String> reuseResult = postToken(form, String.class);
        EntityExchangeResult<String> successorResult = postToken(refreshTokenForm(rotated.getRefreshToken()), String.class);

        assertRefused(reuseResult);
        assertRefused(successorResult);
        String connectionPassiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, MEMBER_CONNECTION_ID);
        assertThat(connectionPassiveId).isNotNull();
        assertThat(retrieveMemberConnectionIds()).doesNotContain(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_revoke_connection_with_its_refresh_token() {
        MultiValueMap<String, String> revokeForm = new LinkedMultiValueMap<>();
        revokeForm.add("token", MEMBER_REFRESH_TOKEN);
        revokeForm.add("token_type_hint", "refresh_token");

        EntityExchangeResult<Void> revokeResult = restTestClient.post()
                .uri(REVOKE_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(revokeForm)
                .exchange()
                .expectBody(Void.class)
                .returnResult();
        EntityExchangeResult<String> refreshResult = postToken(refreshTokenForm(MEMBER_REFRESH_TOKEN), String.class);

        assertThat(revokeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertRefused(refreshResult);
        Integer liveRefreshTokenCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM oauth_refresh_token WHERE oauth_connection_id = ? AND passive_id IS NULL", Integer.class, MEMBER_CONNECTION_ID);
        assertThat(liveRefreshTokenCount).isZero();
        assertThat(retrieveMemberConnectionIds()).doesNotContain(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_answer_ok_when_revoking_unknown_token() {
        MultiValueMap<String, String> revokeForm = new LinkedMultiValueMap<>();
        revokeForm.add("token", "definitely-not-a-token");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(REVOKE_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(revokeForm)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveMemberConnectionIds()).contains(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_refuse_unsupported_grant_type() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", CLIENT_ID);

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_authorization_code_grant_without_code() {
        MultiValueMap<String, String> form = authorizationCodeForm("ignored");
        form.remove("code");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_refresh_grant_without_refresh_token() {
        MultiValueMap<String, String> form = refreshTokenForm("ignored");
        form.remove("refresh_token");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_authorization_code_with_a_wrong_secret() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        String codeId = code.substring(0, code.indexOf('.'));
        MultiValueMap<String, String> form = authorizationCodeForm(codeId + ".not-the-secret");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_refuse_refresh_token_with_a_wrong_secret() {
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN_ID + ".not-the-secret");

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
        assertThat(retrieveMemberConnectionIds()).contains(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_refuse_code_exchange_after_the_connection_was_revoked() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        EntityExchangeResult<Void> revokeResult = revokeMemberConnection();
        MultiValueMap<String, String> form = authorizationCodeForm(code);

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertThat(revokeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertRefused(result);
    }

    @Test
    void should_refuse_refresh_after_the_connection_was_revoked_by_its_owner() {
        EntityExchangeResult<Void> revokeResult = revokeMemberConnection();
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN);

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertThat(revokeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertRefused(result);
    }

    @Test
    void should_refuse_registration_with_fragment_in_redirect_uri() {
        String request = """
                {"client_name":"Fragment","redirect_uris":["https://claude.jinear.test/callback#fragment"]}
                """;

        EntityExchangeResult<String> result = postRegistration(request);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        Integer clientCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM oauth_client WHERE client_name = 'Fragment'", Integer.class);
        assertThat(clientCount).isZero();
    }

    @Test
    void should_refuse_registration_with_custom_scheme_redirect_uri() {
        String request = """
                {"client_name":"Custom","redirect_uris":["myapp://callback"]}
                """;

        EntityExchangeResult<String> result = postRegistration(request);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        Integer clientCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM oauth_client WHERE client_name = 'Custom'", Integer.class);
        assertThat(clientCount).isZero();
    }

    @Test
    void should_revoke_connection_when_revoking_with_a_spent_refresh_token() {
        MultiValueMap<String, String> refreshForm = refreshTokenForm(MEMBER_REFRESH_TOKEN);
        OauthTokenResponse rotated = postToken(refreshForm, OauthTokenResponse.class).getResponseBody();
        MultiValueMap<String, String> revokeForm = new LinkedMultiValueMap<>();
        revokeForm.add("token", MEMBER_REFRESH_TOKEN);

        EntityExchangeResult<Void> revokeResult = postRevoke(revokeForm);
        EntityExchangeResult<String> successorResult = postToken(refreshTokenForm(rotated.getRefreshToken()), String.class);

        assertThat(revokeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertRefused(successorResult);
        assertThat(retrieveMemberConnectionIds()).doesNotContain(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_answer_ok_when_revoking_without_a_token() {
        MultiValueMap<String, String> revokeForm = new LinkedMultiValueMap<>();

        EntityExchangeResult<Void> result = postRevoke(revokeForm);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveMemberConnectionIds()).contains(MEMBER_CONNECTION_ID);
    }

    @Test
    void should_accept_issued_access_token_on_the_mcp_endpoint() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        OauthTokenResponse tokenResponse = postToken(authorizationCodeForm(code), OauthTokenResponse.class).getResponseBody();

        EntityExchangeResult<String> result = postMcpPing(tokenResponse.getAccessToken());

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_refuse_mcp_call_without_a_bearer_token() {
        EntityExchangeResult<String> result = postMcpPing(null);

        assertThat(result.getStatus()).isNotEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody()).doesNotContain("result");
    }

    @Test
    @Disabled("JIN-632")
    void should_answer_mcp_call_without_a_bearer_token_with_an_authentication_challenge() {
        EntityExchangeResult<String> result = postMcpPing(null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(result.getResponseHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE)).isNotBlank();
    }

    @Test
    void should_refuse_mcp_call_with_a_tampered_access_token() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        OauthTokenResponse tokenResponse = postToken(authorizationCodeForm(code), OauthTokenResponse.class).getResponseBody();
        String tamperedToken = tokenResponse.getAccessToken() + "x";

        EntityExchangeResult<String> result = postMcpPing(tamperedToken);

        assertThat(result.getStatus()).isNotEqualTo(HttpStatus.OK);
    }

    @Test
    void should_refuse_mcp_call_after_the_connection_was_revoked() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        OauthTokenResponse tokenResponse = postToken(authorizationCodeForm(code), OauthTokenResponse.class).getResponseBody();
        EntityExchangeResult<String> beforeRevoke = postMcpPing(tokenResponse.getAccessToken());
        EntityExchangeResult<Void> revokeResult = revokeMemberConnection();

        EntityExchangeResult<String> afterRevoke = postMcpPing(tokenResponse.getAccessToken());

        assertThat(beforeRevoke.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(revokeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(afterRevoke.getStatus()).isNotEqualTo(HttpStatus.OK);
    }

    @Test
    @Disabled("JIN-632")
    void should_answer_reused_authorization_code_with_rfc_6749_invalid_grant_error() {
        String code = obtainAuthorizationCode(PENDING_REQUEST_ID);
        MultiValueMap<String, String> form = authorizationCodeForm(code);
        postToken(form, OauthTokenResponse.class);

        EntityExchangeResult<OauthErrorBody> result = postToken(form, OauthErrorBody.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getResponseHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(result.getResponseBody().error()).isEqualTo(INVALID_GRANT);
    }

    @Test
    @Disabled("JIN-632")
    void should_answer_registration_without_redirect_uris_with_invalid_request_error() {
        String request = """
                {"client_name":"Claude"}
                """;

        EntityExchangeResult<OauthErrorBody> result = restTestClient.post()
                .uri(REGISTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request.getBytes(StandardCharsets.UTF_8))
                .exchange()
                .expectBody(OauthErrorBody.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getResponseBody().error()).isEqualTo(INVALID_REQUEST);
    }

    @Test
    void should_refuse_refresh_when_client_id_belongs_to_another_client() {
        MultiValueMap<String, String> form = refreshTokenForm(MEMBER_REFRESH_TOKEN);
        form.set("client_id", OTHER_CLIENT_ID);

        EntityExchangeResult<String> result = postToken(form, String.class);

        assertRefused(result);
    }

    @Test
    void should_keep_the_refresh_token_usable_by_its_client_after_another_client_was_refused() {
        MultiValueMap<String, String> otherClientForm = refreshTokenForm(MEMBER_REFRESH_TOKEN);
        otherClientForm.set("client_id", OTHER_CLIENT_ID);
        MultiValueMap<String, String> ownClientForm = refreshTokenForm(MEMBER_REFRESH_TOKEN);

        EntityExchangeResult<String> refusedResult = postToken(otherClientForm, String.class);
        EntityExchangeResult<OauthTokenResponse> ownClientResult = postToken(ownClientForm, OauthTokenResponse.class);

        assertRefused(refusedResult);
        assertThat(ownClientResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(ownClientResult.getResponseBody().getRefreshToken()).isNotEqualTo(MEMBER_REFRESH_TOKEN);
        List<String> connectionIds = retrieveMemberConnectionIds();
        assertThat(connectionIds).contains(MEMBER_CONNECTION_ID);
    }

    private EntityExchangeResult<Void> revokeMemberConnection() {
        return restTestClient.delete()
                .uri(CONNECTION_URL, MEMBER_CONNECTION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();
    }

    private EntityExchangeResult<Void> postRevoke(MultiValueMap<String, String> revokeForm) {
        return restTestClient.post()
                .uri(REVOKE_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(revokeForm)
                .exchange()
                .expectBody(Void.class)
                .returnResult();
    }

    private EntityExchangeResult<String> postMcpPing(String accessToken) {
        String ping = """
                {"jsonrpc":"2.0","id":1,"method":"ping"}
                """;
        return restTestClient.post()
                .uri(MCP_URL)
                .headers(headers -> {
                    if (accessToken != null) {
                        headers.setBearerAuth(accessToken);
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(ping.getBytes(StandardCharsets.UTF_8))
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }

    private String obtainAuthorizationCode(String requestId) {
        String redirectUrl = approveConsent(requestId);
        return UriComponentsBuilder.fromUriString(redirectUrl).build().getQueryParams().getFirst("code");
    }

    private String approveConsent(String requestId) {
        OauthConsentRequest consentRequest = new OauthConsentRequest();
        consentRequest.setRequestId(requestId);
        consentRequest.setApproved(Boolean.TRUE);
        OauthConsentResponse consentResponse = restTestClient.post()
                .uri(CONSENT_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(consentRequest)
                .exchange()
                .expectBody(OauthConsentResponse.class)
                .returnResult()
                .getResponseBody();
        return consentResponse.getRedirectUrl();
    }

    private List<String> retrieveMemberConnectionIds() {
        OauthConnectionListingResponse response = restTestClient.get()
                .uri(CONNECTION_LIST_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(OauthConnectionListingResponse.class)
                .returnResult()
                .getResponseBody();
        return response.getOauthConnectionDtoList().stream()
                .map(connection -> connection.getOauthConnectionId())
                .toList();
    }

    private MultiValueMap<String, String> authorizationCodeForm(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", REDIRECT_URI);
        form.add("client_id", CLIENT_ID);
        form.add("code_verifier", CODE_VERIFIER);
        form.add("resource", RESOURCE);
        return form;
    }

    private MultiValueMap<String, String> refreshTokenForm(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        form.add("client_id", CLIENT_ID);
        return form;
    }

    private <T> EntityExchangeResult<T> postToken(MultiValueMap<String, String> form, Class<T> responseType) {
        return restTestClient.post()
                .uri(TOKEN_URL)
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .exchange()
                .expectBody(responseType)
                .returnResult();
    }

    private void assertRefused(EntityExchangeResult<String> result) {
        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseBody()).doesNotContain("access_token");
    }

    private EntityExchangeResult<String> postRegistration(String request) {
        return restTestClient.post()
                .uri(REGISTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request.getBytes(StandardCharsets.UTF_8))
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }

    private record OauthErrorBody(String error, @JsonProperty("error_description") String errorDescription) {
    }
}
