package co.jinear.core.controller.mcp;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.manager.mcp.tool.McpToolRegistry;
import co.jinear.core.model.dto.mcp.McpAnalyticsDto;
import co.jinear.core.model.dto.mcp.McpDailyUsageDto;
import co.jinear.core.model.dto.mcp.McpServerInfoDto;
import co.jinear.core.model.dto.mcp.McpToolUsageDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.mcp.McpAnalyticsResponse;
import co.jinear.core.model.response.mcp.McpServerInfoResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/mcp_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/mcp_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class McpManagementControllerIT extends BaseIT {

    private static final String INFO_URL = "/v1/mcp/info";
    private static final String MANIFEST_URL = "/v1/mcp/manifest";
    private static final String WORKSPACE_LOGS_URL = "/v1/mcp/log/list/workspace/{workspaceId}?page={page}";
    private static final String WORKSPACE_ANALYTICS_URL = "/v1/mcp/analytics/workspace/{workspaceId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Autowired
    private McpToolRegistry mcpToolRegistry;

    @Test
    void should_retrieve_server_info_when_the_server_is_turned_on() {
        EntityExchangeResult<McpServerInfoResponse> result = restTestClient.get()
                .uri(INFO_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(McpServerInfoResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        McpServerInfoDto info = result.getResponseBody().getMcpServerInfoDto();
        assertThat(info.getEnabled()).isTrue();
        assertThat(info.getServerUrl()).isEqualTo("https://api.jinear.test/mcp");
    }

    @Test
    void should_retrieve_server_info_as_compact_json() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(INFO_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String rawBody = new String(result.getResponseBodyContent(), StandardCharsets.UTF_8);
        assertThat(rawBody).startsWith("{\"").doesNotContain("\n");
    }

    @Test
    void should_refuse_server_info_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(INFO_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_tool_manifest_as_pretty_printed_json_without_session() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(MANIFEST_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String rawBody = new String(result.getResponseBodyContent(), StandardCharsets.UTF_8);
        assertThat(rawBody)
                .startsWith("{\n  \"tools\" : [ {\n    \"name\" : ")
                .contains("\"name\" : \"get_context\"")
                .contains("\n  \"scopes\" : {\n");
    }

    @Test
    void should_retrieve_every_tool_and_its_scopes_in_the_manifest() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(MANIFEST_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode manifest = result.getResponseBody();
        assertThat(manifest.path("tools").size()).isEqualTo(mcpToolRegistry.all().size());
        assertThat(manifest.at("/scopes/create_topic/0").asString()).isEqualTo("tasks:write");
    }

    @Test
    void should_retrieve_workspace_logs_newest_first_for_workspace_owner() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(WORKSPACE_LOGS_URL, WORKSPACE_ID, 0)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        List<String> logIds = page.path("content").valueStream()
                .map(log -> log.path("mcpToolCallLogId").asString())
                .toList();
        assertThat(logIds).containsExactly("it-mcp-log-update-task", "it-mcp-log-list-tasks");
        assertThat(page.path("totalElements").asLong()).isEqualTo(2L);
        assertThat(page.at("/content/0/toolName").asString()).isEqualTo("update_task");
        assertThat(page.at("/content/0/callStatus").asString()).isEqualTo("TOOL_ERROR");
        assertThat(page.at("/content/0/errorCode").asString()).isEqualTo("invalid_argument");
    }

    @Test
    void should_refuse_workspace_logs_when_account_is_workspace_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_LOGS_URL, WORKSPACE_ID, 0)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_workspace_logs_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_LOGS_URL, WORKSPACE_ID, 0)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_workspace_logs_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(WORKSPACE_LOGS_URL, WORKSPACE_ID, 0)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_workspace_analytics_for_workspace_owner() {
        EntityExchangeResult<McpAnalyticsResponse> result = restTestClient.get()
                .uri(WORKSPACE_ANALYTICS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(McpAnalyticsResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        McpAnalyticsDto analytics = result.getResponseBody().getMcpAnalyticsDto();
        String yesterday = LocalDate.now().minusDays(1).toString();
        assertThat(analytics.getWindowDays()).isEqualTo(30);
        assertThat(analytics.getTotalCalls()).isEqualTo(2L);
        assertThat(analytics.getErrorCalls()).isEqualTo(1L);
        assertThat(analytics.getActiveConnections()).isNull();
        assertThat(analytics.getTopTools())
                .extracting(McpToolUsageDto::getToolName, McpToolUsageDto::getCallCount, McpToolUsageDto::getErrorCount, McpToolUsageDto::getAverageDurationMs)
                .containsExactlyInAnyOrder(tuple("list_tasks", 1L, 0L, 120L), tuple("update_task", 1L, 1L, 80L));
        assertThat(analytics.getDaily())
                .extracting(McpDailyUsageDto::getDate, McpDailyUsageDto::getCallCount, McpDailyUsageDto::getErrorCount)
                .containsExactly(tuple(yesterday, 6L, 1L));
    }

    @Test
    void should_refuse_workspace_analytics_when_account_is_workspace_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_ANALYTICS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_workspace_analytics_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_ANALYTICS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_workspace_analytics_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(WORKSPACE_ANALYTICS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
