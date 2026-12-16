package co.jinear.core.controller.oauth.provider;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.oauth.OauthConnectionListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/oauth_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/oauth_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class OauthConnectionControllerIT extends BaseIT {

    private static final String CONNECTION_LIST_URL = "/v1/oauth/connection/list";
    private static final String CONNECTION_URL = "/v1/oauth/connection/{oauthConnectionId}";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String MEMBER_CONNECTION_ID = "it-oauth-connection-member";
    private static final String MEMBER_REVOKED_CONNECTION_ID = "it-oauth-connection-member-revoked";
    private static final String OWNER_CONNECTION_ID = "it-oauth-connection-owner";
    private static final String MEMBER_REFRESH_TOKEN_ID = "it-oauth-refresh-member";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_the_connections_of_the_current_account() {
        EntityExchangeResult<OauthConnectionListingResponse> result = listConnections(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<OauthConnectionDto> connections = result.getResponseBody().getOauthConnectionDtoList();
        assertThat(connections).hasSize(1);
        OauthConnectionDto connection = connections.get(0);
        assertThat(connection.getOauthConnectionId()).isEqualTo(MEMBER_CONNECTION_ID);
        assertThat(connection.getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(connection.getClientId()).isEqualTo("it-oauth-client-assistant");
        assertThat(connection.getClientName()).isEqualTo("IT Assistant");
        assertThat(connection.getClientDisplayHost()).isEqualTo("it-oauth-client-assistant");
        assertThat(connection.getGrantedScopes()).containsExactly("tasks:read", "tasks:write", "offline_access");
    }

    @Test
    void should_not_list_revoked_connections() {
        EntityExchangeResult<OauthConnectionListingResponse> result = listConnections(MEMBER_ACCOUNT_ID);

        List<String> connectionIds = result.getResponseBody().getOauthConnectionDtoList().stream()
                .map(OauthConnectionDto::getOauthConnectionId)
                .toList();
        assertThat(connectionIds).doesNotContain(MEMBER_REVOKED_CONNECTION_ID);
    }

    @Test
    void should_not_list_the_connections_of_another_account() {
        EntityExchangeResult<OauthConnectionListingResponse> result = listConnections(MEMBER_ACCOUNT_ID);

        List<String> connectionIds = result.getResponseBody().getOauthConnectionDtoList().stream()
                .map(OauthConnectionDto::getOauthConnectionId)
                .toList();
        assertThat(connectionIds).doesNotContain(OWNER_CONNECTION_ID);
    }

    @Test
    void should_list_nothing_for_an_account_without_connections() {
        EntityExchangeResult<OauthConnectionListingResponse> result = listConnections(OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getOauthConnectionDtoList()).isEmpty();
    }

    @Test
    void should_refuse_listing_connections_without_a_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(CONNECTION_LIST_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_revoke_own_connection_with_its_refresh_tokens() {
        EntityExchangeResult<BaseResponse> result = revokeConnection(MEMBER_CONNECTION_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String connectionPassiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, MEMBER_CONNECTION_ID);
        String refreshTokenPassiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_refresh_token WHERE oauth_refresh_token_id = ?", String.class, MEMBER_REFRESH_TOKEN_ID);
        assertThat(connectionPassiveId).isNotNull();
        assertThat(refreshTokenPassiveId).isNotNull();
        EntityExchangeResult<OauthConnectionListingResponse> listResult = listConnections(MEMBER_ACCOUNT_ID);
        assertThat(listResult.getResponseBody().getOauthConnectionDtoList()).isEmpty();
    }

    @Test
    void should_not_touch_other_connections_when_one_is_revoked() {
        revokeConnection(MEMBER_CONNECTION_ID, MEMBER_ACCOUNT_ID);

        String ownerConnectionPassiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, OWNER_CONNECTION_ID);
        assertThat(ownerConnectionPassiveId).isNull();
    }

    @Test
    void should_refuse_revoking_the_connection_of_another_account() {
        EntityExchangeResult<BaseResponse> result = revokeConnection(OWNER_CONNECTION_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        String ownerConnectionPassiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, OWNER_CONNECTION_ID);
        assertThat(ownerConnectionPassiveId).isNull();
    }

    @Test
    void should_refuse_revoking_an_unknown_connection() {
        EntityExchangeResult<BaseResponse> result = revokeConnection("it-oauth-connection-unknown", MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_revoking_a_connection_twice() {
        EntityExchangeResult<BaseResponse> firstResult = revokeConnection(MEMBER_CONNECTION_ID, MEMBER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> secondResult = revokeConnection(MEMBER_CONNECTION_ID, MEMBER_ACCOUNT_ID);

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(secondResult.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_revoking_an_already_revoked_connection() {
        EntityExchangeResult<BaseResponse> result = revokeConnection(MEMBER_REVOKED_CONNECTION_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_revoking_a_connection_without_a_session() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(CONNECTION_URL, MEMBER_CONNECTION_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        String connectionPassiveId = jdbcTemplate.queryForObject(
                "SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, MEMBER_CONNECTION_ID);
        assertThat(connectionPassiveId).isNull();
    }

    private EntityExchangeResult<OauthConnectionListingResponse> listConnections(String accountId) {
        return restTestClient.get()
                .uri(CONNECTION_LIST_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(OauthConnectionListingResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> revokeConnection(String oauthConnectionId, String accountId) {
        return restTestClient.delete()
                .uri(CONNECTION_URL, oauthConnectionId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
