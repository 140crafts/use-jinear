package co.jinear.core.controller.mcp;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.mcp.McpAnalyticsDto;
import co.jinear.core.model.dto.mcp.McpDailyUsageDto;
import co.jinear.core.model.dto.mcp.McpToolUsageDto;
import co.jinear.core.model.response.mcp.McpAnalyticsResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/mcp_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/mcp_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class McpAdminControllerIT extends BaseIT {

    private static final String ANALYTICS_URL = "/v1/admin/mcp/analytics";
    private static final String LOGS_URL = "/v1/admin/mcp/log/list?page={page}";
    private static final String ADMIN_ACCOUNT_ID = "it-account-owner";

    @Test
    void should_retrieve_instance_analytics_for_admin() {
        EntityExchangeResult<McpAnalyticsResponse> result = restTestClient.get()
                .uri(ANALYTICS_URL)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(McpAnalyticsResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        McpAnalyticsDto analytics = result.getResponseBody().getMcpAnalyticsDto();
        String yesterday = LocalDate.now().minusDays(1).toString();
        assertThat(analytics.getWindowDays()).isEqualTo(30);
        assertThat(analytics.getTotalCalls()).isEqualTo(3L);
        assertThat(analytics.getErrorCalls()).isEqualTo(1L);
        assertThat(analytics.getActiveConnections()).isEqualTo(2L);
        assertThat(analytics.getTopTools())
                .extracting(McpToolUsageDto::getToolName, McpToolUsageDto::getCallCount, McpToolUsageDto::getErrorCount, McpToolUsageDto::getAverageDurationMs)
                .containsExactly(tuple("list_tasks", 2L, 0L, 80L), tuple("update_task", 1L, 1L, 80L));
        assertThat(analytics.getDaily())
                .extracting(McpDailyUsageDto::getDate, McpDailyUsageDto::getCallCount, McpDailyUsageDto::getErrorCount)
                .containsExactly(tuple(yesterday, 10L, 1L));
    }

    @Test
    void should_retrieve_every_log_newest_first_for_admin() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(LOGS_URL, 0)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        List<String> logIds = page.path("content").valueStream()
                .map(log -> log.path("mcpToolCallLogId").asString())
                .toList();
        assertThat(logIds).containsExactly("it-mcp-log-outsider", "it-mcp-log-update-task", "it-mcp-log-list-tasks");
        assertThat(page.path("totalElements").asLong()).isEqualTo(3L);
        assertThat(page.path("size").asInt()).isEqualTo(25);
        assertThat(page.at("/content/0/workspaceId").asString()).isEqualTo("it-workspace-outsider");
    }

    @Test
    void should_retrieve_empty_page_after_the_last_log_for_admin() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(LOGS_URL, 1)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        assertThat(page.path("content").size()).isZero();
        assertThat(page.path("number").asInt()).isEqualTo(1);
        assertThat(page.path("totalElements").asLong()).isEqualTo(3L);
    }

    @Test
    void should_refuse_instance_analytics_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ANALYTICS_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_log_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(LOGS_URL, 0)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
