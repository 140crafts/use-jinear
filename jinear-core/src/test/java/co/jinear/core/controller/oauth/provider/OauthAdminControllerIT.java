package co.jinear.core.controller.oauth.provider;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/oauth_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/oauth_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class OauthAdminControllerIT extends BaseIT {

    private static final String CLIENT_LIST_URL = "/v1/admin/oauth/client/list";
    private static final String CLIENT_URL = "/v1/admin/oauth/client";
    private static final String TOKEN_URL = "/v1/oauth/token";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String ASSISTANT_CLIENT_ID = "it-oauth-client-assistant";
    private static final String DESKTOP_CLIENT_ID = "it-oauth-client-desktop";
    private static final String REVOKED_CLIENT_ID = "it-oauth-client-revoked";
    private static final String MEMBER_REFRESH_TOKEN = "it-oauth-refresh-member.it-refresh-secret";
    private static final String MEMBER_REFRESH_TOKEN_ID = "it-oauth-refresh-member";
    private static final String MEMBER_CONNECTION_ID = "it-oauth-connection-member";
    private static final String OWNER_CONNECTION_ID = "it-oauth-connection-owner";
    private static final String INVALID_CLIENT_ERROR_CODE = "700";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void should_list_active_clients_newest_first() {
        EntityExchangeResult<String> result = listClients(0, buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = jsonMapper.readTree(result.getResponseBody()).get("data");
        assertThat(page.get("totalElements").asLong()).isEqualTo(2);
        assertThat(page.get("number").asInt()).isZero();
        JsonNode content = page.get("content");
        assertThat(content).hasSize(2);
        assertThat(content.get(0).get("clientId").asString()).isEqualTo(DESKTOP_CLIENT_ID);
        assertThat(content.get(1).get("clientId").asString()).isEqualTo(ASSISTANT_CLIENT_ID);
    }

    @Test
    void should_expose_the_registration_details_of_each_client() {
        EntityExchangeResult<String> result = listClients(0, buildAdminHeaders(OWNER_ACCOUNT_ID));

        JsonNode assistant = jsonMapper.readTree(result.getResponseBody()).get("data").get("content").get(1);
        assertThat(assistant.get("clientName").asString()).isEqualTo("IT Assistant");
        assertThat(assistant.get("clientUri").asString()).isEqualTo("https://assistant.jinear.test");
        assertThat(assistant.get("logoUri").asString()).isEqualTo("https://assistant.jinear.test/logo.png");
        assertThat(assistant.get("redirectUris").get(0).asString()).isEqualTo("https://assistant.jinear.test/callback");
        assertThat(assistant.get("registrationType").asString()).isEqualTo("DCR");
    }

    @Test
    void should_not_list_revoked_clients() {
        EntityExchangeResult<String> result = listClients(0, buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getResponseBody()).doesNotContain(REVOKED_CLIENT_ID);
    }

    @Test
    void should_return_an_empty_page_past_the_last_one() {
        EntityExchangeResult<String> result = listClients(1, buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = jsonMapper.readTree(result.getResponseBody()).get("data");
        assertThat(page.get("content")).isEmpty();
        assertThat(page.get("number").asInt()).isEqualTo(1);
    }

    @Test
    void should_refuse_listing_clients_for_a_non_admin() {
        EntityExchangeResult<String> result = listClients(0, buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseBody()).doesNotContain(ASSISTANT_CLIENT_ID);
    }

    @Test
    void should_refuse_listing_clients_without_a_session() {
        EntityExchangeResult<String> result = listClients(0, buildGuestHeaders());

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_revoke_a_client() {
        EntityExchangeResult<BaseResponse> result = revokeClient(ASSISTANT_CLIENT_ID, buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_client WHERE client_id = ?", String.class, ASSISTANT_CLIENT_ID);
        assertThat(passiveId).isNotNull();
        EntityExchangeResult<String> listResult = listClients(0, buildAdminHeaders(OWNER_ACCOUNT_ID));
        assertThat(listResult.getResponseBody()).doesNotContain(ASSISTANT_CLIENT_ID);
        assertThat(listResult.getResponseBody()).contains(DESKTOP_CLIENT_ID);
    }

    @Test
    void should_refuse_revoking_a_client_for_a_non_admin() {
        EntityExchangeResult<BaseResponse> result = revokeClient(ASSISTANT_CLIENT_ID, buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        String passiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_client WHERE client_id = ?", String.class, ASSISTANT_CLIENT_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_revoking_a_client_without_a_session() {
        EntityExchangeResult<BaseResponse> result = revokeClient(ASSISTANT_CLIENT_ID, buildGuestHeaders());

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        String passiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_client WHERE client_id = ?", String.class, ASSISTANT_CLIENT_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_revoking_an_unknown_client() {
        EntityExchangeResult<BaseResponse> result = revokeClient("it-oauth-client-unknown", buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_answer_revoking_an_unknown_client_with_the_jinear_error_envelope() {
        EntityExchangeResult<BaseResponse> result = revokeClient("it-oauth-client-unknown", buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(INVALID_CLIENT_ERROR_CODE);
    }

    @Test
    void should_refuse_revoking_a_client_twice() {
        EntityExchangeResult<BaseResponse> firstResult = revokeClient(ASSISTANT_CLIENT_ID, buildAdminHeaders(OWNER_ACCOUNT_ID));

        EntityExchangeResult<BaseResponse> secondResult = revokeClient(ASSISTANT_CLIENT_ID, buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(secondResult.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    @Disabled("JIN-633")
    void should_refuse_revoking_without_a_client_id() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CLIENT_URL)
                .headers(headers -> headers.addAll(buildAdminHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_end_connections_and_refresh_tokens_of_the_revoked_client_only() {
        EntityExchangeResult<BaseResponse> result = revokeClient(ASSISTANT_CLIENT_ID, buildAdminHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String memberConnectionPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, MEMBER_CONNECTION_ID);
        String memberRefreshTokenPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM oauth_refresh_token WHERE oauth_refresh_token_id = ?", String.class, MEMBER_REFRESH_TOKEN_ID);
        String ownerConnectionPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, OWNER_CONNECTION_ID);
        assertThat(memberConnectionPassiveId).isNotNull();
        assertThat(memberRefreshTokenPassiveId).isNotNull();
        assertThat(ownerConnectionPassiveId).isNull();
    }

    @Test
    void should_refuse_refresh_with_a_client_that_an_admin_revoked() {
        revokeClient(ASSISTANT_CLIENT_ID, buildAdminHeaders(OWNER_ACCOUNT_ID));
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", MEMBER_REFRESH_TOKEN);
        form.add("client_id", ASSISTANT_CLIENT_ID);

        EntityExchangeResult<String> result = restTestClient.post()
                .uri(TOKEN_URL)
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseBody()).doesNotContain("access_token");
    }

    private EntityExchangeResult<String> listClients(int page, HttpHeaders authenticationHeaders) {
        return restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(CLIENT_LIST_URL).queryParam("page", page).build())
                .headers(headers -> headers.addAll(authenticationHeaders))
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> revokeClient(String clientId, HttpHeaders authenticationHeaders) {
        return restTestClient.delete()
                .uri(uriBuilder -> uriBuilder.path(CLIENT_URL).queryParam("clientId", clientId).build())
                .headers(headers -> headers.addAll(authenticationHeaders))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
