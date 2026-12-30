package co.jinear.core.controller.agent;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.account.AccountType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class AgentControllerIT extends BaseIT {

    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String MCP_URL = "/mcp";
    private static final List<String> TASK_SCOPES = List.of("workspace:read", "tasks:read", "tasks:write");
    private static final List<String> READ_SCOPES = List.of("workspace:read", "tasks:read");
    private static final String LIST_WORKSPACES = toolCall("list_workspaces", "{}");
    private static final String CREATE_TOPIC = toolCall("create_topic",
            "{\"workspaceId\":\"" + WORKSPACE_ID + "\",\"projectId\":\"" + PROJECT_ID + "\",\"name\":\"Agents\",\"tag\":\"AG\",\"color\":\"1C7ED6\"}");

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_create_an_agent_account_that_has_no_email_and_no_password() {
        EntityExchangeResult<JsonNode> created = createAgent(OWNER_ACCOUNT_ID, "Review Bot", TASK_SCOPES);

        assertThat(created.getStatus()).isEqualTo(HttpStatus.CREATED);
        JsonNode credential = created.getResponseBody().path("data");
        String agentAccountId = credential.path("accountId").asString();
        assertThat(credential.path("token").asString()).startsWith("jna_");
        assertThat(credential.path("setupCode").asString()).startsWith("jna_setup_");
        Map<String, Object> account = jdbcTemplate.queryForMap("select email, account_type, ghost from account where account_id = ?", agentAccountId);
        assertThat(account).containsEntry("email", null).containsEntry("account_type", AccountType.AGENT.getValue()).containsEntry("ghost", false);
        assertThat(count("select count(*) from account_password where account_id = ?", agentAccountId)).isZero();
        assertThat(jdbcTemplate.queryForObject("select username from username where related_object_id = ?", String.class, agentAccountId))
                .isEqualTo("review-bot");
        assertThat(jdbcTemplate.queryForObject("select role from workspace_member where account_id = ? and workspace_id = ? and passive_id is null",
                String.class, agentAccountId, WORKSPACE_ID)).isEqualTo("MEMBER");
        assertThat(jdbcTemplate.queryForObject("select provider from session_info where account_id = ?", String.class, agentAccountId))
                .isEqualTo("OAUTH_CONNECTION");
        Map<String, Object> agent = jdbcTemplate.queryForMap("select owner_account_id, name, hashed_token from agent where account_id = ?", agentAccountId);
        assertThat(agent).containsEntry("owner_account_id", OWNER_ACCOUNT_ID).containsEntry("name", "Review Bot");
        assertThat(agent.get("hashed_token").toString()).hasSize(64).doesNotContain(credential.path("token").asString());
    }

    @Test
    void should_list_the_agents_of_the_workspace_without_their_tokens() {
        String agentAccountId = createAgent(OWNER_ACCOUNT_ID, "Review Bot", TASK_SCOPES).getResponseBody().at("/data/accountId").asString();

        EntityExchangeResult<JsonNode> listed = exchange(restTestClient.get().uri("/v1/agent/workspace/" + WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID))));

        assertThat(listed.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode agents = listed.getResponseBody().path("data");
        assertThat(agents.size()).isEqualTo(1);
        assertThat(agents.at("/0/accountId").asString()).isEqualTo(agentAccountId);
        assertThat(agents.at("/0/ownerAccountId").asString()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(agents.at("/0/account/username").asString()).isEqualTo("review-bot");
        assertThat(agents.at("/0/grantedScopes").valueStream().map(JsonNode::asString).toList()).containsExactlyInAnyOrderElementsOf(TASK_SCOPES);
        assertThat(agents.at("/0/token").isMissingNode()).isTrue();
        assertThat(agents.at("/0/hashedToken").isMissingNode()).isTrue();
    }

    @Test
    void should_not_let_a_workspace_member_who_is_not_an_admin_create_an_agent() {
        EntityExchangeResult<JsonNode> created = createAgent(MEMBER_ACCOUNT_ID, "Member Bot", TASK_SCOPES);

        assertThat(created.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(count("select count(*) from agent")).isZero();
        assertThat(count("select count(*) from account where account_type = " + AccountType.AGENT.getValue())).isZero();
    }

    @Test
    void should_refuse_offline_access_for_an_agent() {
        EntityExchangeResult<JsonNode> created = createAgent(OWNER_ACCOUNT_ID, "Review Bot", List.of("tasks:read", "offline_access"));

        assertThat(created.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(created.getResponseBody().path("errorCode").asString()).isEqualTo("23001");
        assertThat(count("select count(*) from agent")).isZero();
    }

    @Test
    void should_sign_in_to_mcp_with_a_valid_agent_token() {
        String token = createAgent(OWNER_ACCOUNT_ID, "Review Bot", TASK_SCOPES).getResponseBody().at("/data/token").asString();

        EntityExchangeResult<JsonNode> result = postToMcp(token, LIST_WORKSPACES);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().at("/result/isError").asBoolean()).isFalse();
        assertThat(result.getResponseBody().at("/result/structuredContent/items/0/workspaceId").asString()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_show_the_agent_as_the_author_of_its_activities_after_it_is_added_to_a_project() {
        JsonNode credential = createAgent(OWNER_ACCOUNT_ID, "Review Bot", TASK_SCOPES).getResponseBody().path("data");
        String agentAccountId = credential.path("accountId").asString();
        String agentSessionId = jdbcTemplate.queryForObject("select session_info_id from session_info where account_id = ?", String.class, agentAccountId);
        String addProjectMember = "{\"accountId\":\"" + agentAccountId + "\",\"projectId\":\"" + PROJECT_ID + "\",\"role\":\"MEMBER\"}";
        EntityExchangeResult<JsonNode> added = exchange(restTestClient.post().uri("/v1/project/member")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(jsonMapper.readTree(addProjectMember)));

        EntityExchangeResult<JsonNode> result = postToMcp(credential.path("token").asString(), CREATE_TOPIC);

        assertThat(added.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().at("/result/isError").asBoolean()).isFalse();
        String topicId = result.getResponseBody().at("/result/structuredContent/topic/topicId").asString();
        Map<String, Object> activity = jdbcTemplate.queryForMap(
                "select performed_by, performed_by_session_id from workspace_activity where related_object_id = ? and activity_type = ?",
                topicId, "TOPIC_INITIALIZED");
        assertThat(activity).containsEntry("performed_by", agentAccountId).containsEntry("performed_by_session_id", agentSessionId);
    }

    @Test
    void should_refuse_a_tool_that_needs_a_scope_the_agent_was_not_granted() {
        String token = createAgent(OWNER_ACCOUNT_ID, "Reader Bot", READ_SCOPES).getResponseBody().at("/data/token").asString();

        EntityExchangeResult<JsonNode> result = postToMcp(token, CREATE_TOPIC);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE)).contains("error=\"insufficient_scope\"");
    }

    @Test
    void should_stop_the_token_at_once_when_the_agent_is_revoked() {
        JsonNode credential = createAgent(OWNER_ACCOUNT_ID, "Review Bot", TASK_SCOPES).getResponseBody().path("data");
        String token = credential.path("token").asString();
        String agentId = credential.path("agentId").asString();
        assertThat(postToMcp(token, LIST_WORKSPACES).getStatus()).isEqualTo(HttpStatus.OK);

        EntityExchangeResult<JsonNode> revoked = exchange(restTestClient.delete().uri("/v1/agent/" + agentId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID))));
        EntityExchangeResult<JsonNode> result = postToMcp(token, LIST_WORKSPACES);

        assertThat(revoked.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(result.getResponseHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE)).contains("error=\"invalid_token\"");
        String agentAccountId = credential.path("accountId").asString();
        assertThat(jdbcTemplate.queryForObject("select end_reason from session_info where account_id = ?", String.class, agentAccountId)).isNotNull();
        assertThat(count("select count(*) from oauth_connection where account_id = ? and passive_id is null", agentAccountId)).isZero();
    }

    @Test
    void should_stop_the_old_token_at_once_when_the_token_is_regenerated() {
        JsonNode credential = createAgent(OWNER_ACCOUNT_ID, "Review Bot", TASK_SCOPES).getResponseBody().path("data");
        String oldToken = credential.path("token").asString();
        String agentId = credential.path("agentId").asString();
        assertThat(postToMcp(oldToken, LIST_WORKSPACES).getStatus()).isEqualTo(HttpStatus.OK);

        EntityExchangeResult<JsonNode> regenerated = exchange(restTestClient.post().uri("/v1/agent/" + agentId + "/token")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID))));
        String newToken = regenerated.getResponseBody().at("/data/token").asString();

        assertThat(regenerated.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(newToken).startsWith("jna_").isNotEqualTo(oldToken);
        assertThat(postToMcp(oldToken, LIST_WORKSPACES).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(postToMcp(newToken, LIST_WORKSPACES).getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_not_let_a_workspace_member_who_is_not_an_admin_regenerate_or_revoke_an_agent() {
        JsonNode credential = createAgent(OWNER_ACCOUNT_ID, "Review Bot", TASK_SCOPES).getResponseBody().path("data");
        String agentId = credential.path("agentId").asString();

        EntityExchangeResult<JsonNode> regenerated = exchange(restTestClient.post().uri("/v1/agent/" + agentId + "/token")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID))));
        EntityExchangeResult<JsonNode> revoked = exchange(restTestClient.delete().uri("/v1/agent/" + agentId)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID))));

        assertThat(regenerated.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(revoked.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(postToMcp(credential.path("token").asString(), LIST_WORKSPACES).getStatus()).isEqualTo(HttpStatus.OK);
    }

    private EntityExchangeResult<JsonNode> createAgent(String accountId, String name, List<String> scopes) {
        String body = jsonMapper.writeValueAsString(Map.of("name", name, "scopes", scopes));
        return exchange(restTestClient.post().uri("/v1/agent/workspace/" + WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(jsonMapper.readTree(body)));
    }

    private EntityExchangeResult<JsonNode> postToMcp(String token, String body) {
        HttpHeaders headers = buildGuestHeaders();
        headers.setBearerAuth(token);
        return exchange(restTestClient.post().uri(MCP_URL)
                .headers(requestHeaders -> requestHeaders.addAll(headers))
                .body(jsonMapper.readTree(body)));
    }

    private EntityExchangeResult<JsonNode> exchange(RestTestClient.RequestHeadersSpec<?> request) {
        return request.exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private Long count(String sql, Object... arguments) {
        return jdbcTemplate.queryForObject(sql, Long.class, arguments);
    }

    private static String toolCall(String toolName, String arguments) {
        return "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"" + toolName + "\",\"arguments\":" + arguments + "}}";
    }
}
