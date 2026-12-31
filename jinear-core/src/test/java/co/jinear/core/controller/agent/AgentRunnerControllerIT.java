package co.jinear.core.controller.agent;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.system.oauth.OauthTokenHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/mcp_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/mcp_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AgentRunnerControllerIT extends BaseIT {

    private static final String LOGIN_URL = "/v1/agent-runner/login";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String OWNER_CONNECTION_ID = "it-oauth-connection-owner";
    private static final String CLIENT_ID = "https://assistant.jinear.test/client.json";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final Map<String, Object> LIST_WORKSPACES = Map.of(
            "jsonrpc", "2.0", "id", 1, "method", "tools/call", "params", Map.of("name", "list_workspaces", "arguments", Map.of()));

    @Autowired
    private OauthTokenHelper oauthTokenHelper;

    @Test
    void should_give_a_new_token_on_login_and_stop_the_previous_token_at_once() {
        JsonNode agent = createAgent();
        String firstToken = agent.path("token").asString();

        EntityExchangeResult<JsonNode> login = login(bearerHeaders(firstToken));

        assertThat(login.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode loggedInAgent = login.getResponseBody().path("data");
        String secondToken = loggedInAgent.path("token").asString();
        assertThat(secondToken).startsWith("jna_").isNotEqualTo(firstToken);
        assertThat(loggedInAgent.path("agentId").asString()).isEqualTo(agent.path("agentId").asString());
        assertThat(loggedInAgent.path("accountId").asString()).isEqualTo(agent.path("accountId").asString());
        assertThat(loggedInAgent.path("workspaceId").asString()).isEqualTo(WORKSPACE_ID);
        assertThat(loggedInAgent.path("name").asString()).isEqualTo("Review Bot");
        assertThat(callMcp(firstToken).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(login(bearerHeaders(firstToken)).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(callMcp(secondToken).getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_refuse_the_login_of_a_revoked_agent() {
        JsonNode agent = createAgent();
        send(HttpMethod.DELETE, "/v1/agent/" + agent.path("agentId").asString(), buildMemberHeaders(OWNER_ACCOUNT_ID), Map.of());

        EntityExchangeResult<JsonNode> login = login(bearerHeaders(agent.path("token").asString()));

        assertThat(login.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_people_and_their_oauth_tokens_on_the_agent_runner_path() {
        String oauthTokenOfPerson = oauthTokenHelper.generateAccessToken(OWNER_ACCOUNT_ID, OWNER_CONNECTION_ID, CLIENT_ID,
                Set.of("workspace:read"), Date.from(Instant.now().plus(Duration.ofHours(1))));

        assertThat(callMcp(oauthTokenOfPerson).getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(login(bearerHeaders(oauthTokenOfPerson)).getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        assertThat(login(buildMemberHeaders(OWNER_ACCOUNT_ID)).getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        assertThat(login(buildAdminHeaders(OWNER_ACCOUNT_ID)).getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        assertThat(login(buildGuestHeaders()).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_not_accept_an_agent_token_on_the_api_that_people_use() {
        String token = createAgent().path("token").asString();

        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri("/v1/agent/workspace/" + WORKSPACE_ID)
                .headers(headers -> headers.addAll(bearerHeaders(token)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private JsonNode createAgent() {
        EntityExchangeResult<JsonNode> created = send(HttpMethod.POST, "/v1/agent/workspace/" + WORKSPACE_ID, buildMemberHeaders(OWNER_ACCOUNT_ID),
                Map.of("name", "Review Bot", "scopes", List.of("workspace:read", "tasks:read")));
        assertThat(created.getStatus()).isEqualTo(HttpStatus.CREATED);
        return created.getResponseBody().path("data");
    }

    private EntityExchangeResult<JsonNode> login(HttpHeaders headers) {
        return send(HttpMethod.POST, LOGIN_URL, headers, Map.of());
    }

    private EntityExchangeResult<JsonNode> callMcp(String token) {
        return send(HttpMethod.POST, "/mcp", bearerHeaders(token), LIST_WORKSPACES);
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = buildGuestHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    private EntityExchangeResult<JsonNode> send(HttpMethod method, String url, HttpHeaders requestHeaders, Object body) {
        return restTestClient.method(method)
                .uri(url)
                .headers(headers -> headers.addAll(requestHeaders))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }
}
