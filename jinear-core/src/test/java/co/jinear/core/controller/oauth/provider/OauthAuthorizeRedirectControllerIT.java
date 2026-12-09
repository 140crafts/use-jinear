package co.jinear.core.controller.oauth.provider;

import co.jinear.core.configuration.BaseIT;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/oauth_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/oauth_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class OauthAuthorizeRedirectControllerIT extends BaseIT {

    private static final String AUTHORIZE_URL = "/v1/oauth/authorize";
    private static final String CLIENT_ID = "it-oauth-client-assistant";
    private static final String DESKTOP_CLIENT_ID = "it-oauth-client-desktop";
    private static final String REVOKED_CLIENT_ID = "it-oauth-client-revoked";
    private static final String REDIRECT_URI = "https://assistant.jinear.test/callback";
    private static final String DESKTOP_REDIRECT_URI = "http://127.0.0.1:51763/callback";
    private static final String RESOURCE = "https://api.jinear.test/mcp";
    private static final String CODE_CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";
    private static final String CONSENT_SCREEN_PREFIX = "https://app.jinear.test/oauth/consent?request_id=";
    private static final String STATE = "client-state";
    private static final int SEEDED_REQUEST_COUNT = 5;
    private static final String REQUEST_COUNT_SQL = "SELECT COUNT(*) FROM oauth_authorization_request";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_park_the_request_and_redirect_to_the_consent_screen() {
        Integer requestCountBefore = jdbcTemplate.queryForObject(REQUEST_COUNT_SQL, Integer.class);
        Map<String, String> parameters = validParameters();
        parameters.put("scope", "tasks:read offline_access");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        String location = result.getResponseHeaders().getLocation().toString();
        assertThat(location).startsWith(CONSENT_SCREEN_PREFIX);
        String requestId = location.substring(CONSENT_SCREEN_PREFIX.length());
        Map<String, Object> parked = jdbcTemplate.queryForMap(
                "SELECT client_id, redirect_uri, scope, state, code_challenge, code_challenge_method, resource, completed_at FROM oauth_authorization_request WHERE oauth_authorization_request_id = ?",
                requestId);
        assertThat(parked)
                .containsEntry("client_id", CLIENT_ID)
                .containsEntry("redirect_uri", REDIRECT_URI)
                .containsEntry("scope", "tasks:read offline_access")
                .containsEntry("state", STATE)
                .containsEntry("code_challenge", CODE_CHALLENGE)
                .containsEntry("code_challenge_method", "S256")
                .containsEntry("resource", RESOURCE)
                .containsEntry("completed_at", null);
        Integer requestCountAfter = jdbcTemplate.queryForObject(REQUEST_COUNT_SQL, Integer.class);
        assertThat(requestCountAfter).isEqualTo(requestCountBefore + 1);
    }

    @Test
    void should_request_every_scope_when_none_is_given() {
        Map<String, String> parameters = validParameters();

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        String scope = retrieveParkedScope(result);
        assertThat(scope).isEqualTo("workspace:read tasks:read tasks:write calendar:read notes:read notes:write files:read offline_access");
    }

    @Test
    void should_drop_unknown_scopes_from_the_parked_request() {
        Map<String, String> parameters = validParameters();
        parameters.put("scope", "tasks:read admin:everything");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(retrieveParkedScope(result)).isEqualTo("tasks:read");
    }

    @Test
    void should_accept_the_resource_with_a_trailing_slash_and_other_case() {
        Map<String, String> parameters = validParameters();
        parameters.put("resource", "https://API.jinear.test/mcp/");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseHeaders().getLocation().toString()).startsWith(CONSENT_SCREEN_PREFIX);
    }

    @Test
    void should_accept_any_port_on_a_registered_loopback_redirect_uri() {
        Map<String, String> parameters = validParameters();
        parameters.put("client_id", DESKTOP_CLIENT_ID);
        parameters.put("redirect_uri", DESKTOP_REDIRECT_URI);
        parameters.remove("resource");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        String requestId = result.getResponseHeaders().getLocation().toString().substring(CONSENT_SCREEN_PREFIX.length());
        String parkedRedirectUri = jdbcTemplate.queryForObject(
                "SELECT redirect_uri FROM oauth_authorization_request WHERE oauth_authorization_request_id = ?", String.class, requestId);
        assertThat(parkedRedirectUri).isEqualTo(DESKTOP_REDIRECT_URI);
    }

    @Test
    void should_refuse_unregistered_redirect_uri_without_redirecting_to_it() {
        Integer requestCountBefore = jdbcTemplate.queryForObject(REQUEST_COUNT_SQL, Integer.class);
        Map<String, String> parameters = validParameters();
        parameters.put("redirect_uri", "https://evil.jinear.test/callback");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
        Integer requestCountAfter = jdbcTemplate.queryForObject(REQUEST_COUNT_SQL, Integer.class);
        assertThat(requestCountAfter).isEqualTo(requestCountBefore);
    }

    @Test
    void should_refuse_redirect_uri_that_only_shares_the_registered_prefix() {
        Map<String, String> parameters = validParameters();
        parameters.put("redirect_uri", REDIRECT_URI + "/../steal");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_loopback_redirect_uri_with_another_path() {
        Map<String, String> parameters = validParameters();
        parameters.put("client_id", DESKTOP_CLIENT_ID);
        parameters.put("redirect_uri", "http://127.0.0.1:51763/steal");
        parameters.remove("resource");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_missing_redirect_uri() {
        Map<String, String> parameters = validParameters();
        parameters.remove("redirect_uri");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_unknown_client() {
        Map<String, String> parameters = validParameters();
        parameters.put("client_id", "it-oauth-client-unknown");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_missing_client() {
        Map<String, String> parameters = validParameters();
        parameters.remove("client_id");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_client_whose_registration_was_revoked() {
        Map<String, String> parameters = validParameters();
        parameters.put("client_id", REVOKED_CLIENT_ID);
        parameters.put("redirect_uri", "https://revoked.jinear.test/callback");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_metadata_document_client_id_that_points_to_a_loopback_host() {
        Map<String, String> parameters = validParameters();
        parameters.put("client_id", "https://localhost/client.json");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_metadata_document_client_id_that_points_to_a_private_address() {
        Map<String, String> parameters = validParameters();
        parameters.put("client_id", "https://10.0.0.1/client.json");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_refuse_metadata_document_client_id_without_a_path() {
        Map<String, String> parameters = validParameters();
        parameters.put("client_id", "https://assistant.jinear.test/");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseHeaders().getLocation()).isNull();
    }

    @Test
    void should_return_unsupported_response_type_to_the_client_redirect_uri() {
        Map<String, String> parameters = validParameters();
        parameters.put("response_type", "token");

        EntityExchangeResult<String> result = authorize(parameters);

        assertErrorRedirect(result, "unsupported_response_type");
    }

    @Test
    void should_return_invalid_request_to_the_client_when_the_code_challenge_is_missing() {
        Map<String, String> parameters = validParameters();
        parameters.remove("code_challenge");

        EntityExchangeResult<String> result = authorize(parameters);

        assertErrorRedirect(result, "invalid_request");
    }

    @Test
    void should_return_invalid_request_to_the_client_when_the_code_challenge_is_blank() {
        Map<String, String> parameters = validParameters();
        parameters.put("code_challenge", " ");

        EntityExchangeResult<String> result = authorize(parameters);

        assertErrorRedirect(result, "invalid_request");
    }

    @Test
    void should_return_invalid_request_to_the_client_when_the_plain_method_is_used() {
        Map<String, String> parameters = validParameters();
        parameters.put("code_challenge_method", "plain");

        EntityExchangeResult<String> result = authorize(parameters);

        assertErrorRedirect(result, "invalid_request");
    }

    @Test
    void should_return_invalid_request_to_the_client_when_the_challenge_method_is_missing() {
        Map<String, String> parameters = validParameters();
        parameters.remove("code_challenge_method");

        EntityExchangeResult<String> result = authorize(parameters);

        assertErrorRedirect(result, "invalid_request");
    }

    @Test
    void should_return_invalid_target_to_the_client_when_the_resource_is_another_server() {
        Map<String, String> parameters = validParameters();
        parameters.put("resource", "https://someone-else.jinear.test/mcp");

        EntityExchangeResult<String> result = authorize(parameters);

        assertErrorRedirect(result, "invalid_target");
    }

    @Test
    @Disabled("JIN-632")
    void should_render_a_refusal_page_when_the_redirect_uri_is_not_registered() {
        Map<String, String> parameters = validParameters();
        parameters.put("redirect_uri", "https://evil.jinear.test/callback");

        EntityExchangeResult<String> result = authorize(parameters);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getResponseHeaders().getContentType().toString()).startsWith("text/html");
        assertThat(result.getResponseBody()).contains("Connection request refused");
    }

    private void assertErrorRedirect(EntityExchangeResult<String> result, String expectedError) {
        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        URI location = result.getResponseHeaders().getLocation();
        UriComponents redirect = UriComponentsBuilder.fromUri(location).build();
        assertThat(redirect.getHost()).isEqualTo("assistant.jinear.test");
        assertThat(redirect.getPath()).isEqualTo("/callback");
        assertThat(redirect.getQueryParams().getFirst("error")).isEqualTo(expectedError);
        assertThat(redirect.getQueryParams().getFirst("state")).isEqualTo(STATE);
        assertThat(redirect.getQueryParams().getFirst("code")).isNull();
        Integer requestCount = jdbcTemplate.queryForObject(REQUEST_COUNT_SQL, Integer.class);
        assertThat(requestCount).isEqualTo(SEEDED_REQUEST_COUNT);
    }

    private String retrieveParkedScope(EntityExchangeResult<String> result) {
        String requestId = result.getResponseHeaders().getLocation().toString().substring(CONSENT_SCREEN_PREFIX.length());
        return jdbcTemplate.queryForObject(
                "SELECT scope FROM oauth_authorization_request WHERE oauth_authorization_request_id = ?", String.class, requestId);
    }

    private Map<String, String> validParameters() {
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("response_type", "code");
        parameters.put("client_id", CLIENT_ID);
        parameters.put("redirect_uri", REDIRECT_URI);
        parameters.put("state", STATE);
        parameters.put("code_challenge", CODE_CHALLENGE);
        parameters.put("code_challenge_method", "S256");
        parameters.put("resource", RESOURCE);
        return parameters;
    }

    private EntityExchangeResult<String> authorize(Map<String, String> parameters) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(AUTHORIZE_URL);
        parameters.forEach(builder::queryParam);
        URI authorizeUri = builder.encode().build().toUri();
        return restTestClient.get()
                .uri(authorizeUri)
                .header(HttpHeaders.ACCEPT, "text/html")
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }
}
