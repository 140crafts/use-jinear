package co.jinear.core.repository.mcp;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.mcp.McpToolCallLog;
import co.jinear.core.model.enumtype.mcp.McpToolCallStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/mcp_tool_call_log_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/mcp_tool_call_log_repository_revert.sql")
class McpToolCallLogRepositoryTest extends BaseJpaTest {

    private static final Date WINDOW_START = Date.from(Instant.parse("2026-01-03T00:00:00Z"));

    @Autowired
    private McpToolCallLogRepository mcpToolCallLogRepository;

    @Test
    void should_list_every_active_log_newest_first_in_pages() {
        PageRequest pageRequest = PageRequest.of(0, 2);

        Page<McpToolCallLog> page = mcpToolCallLogRepository.findAllByPassiveIdIsNullOrderByCreatedDateDesc(pageRequest);

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getContent()).extracting(McpToolCallLog::getMcpToolCallLogId).containsExactly("jpa-mcp-log-4", "jpa-mcp-log-3");
    }

    @Test
    void should_list_only_the_active_logs_of_the_workspace_newest_first() {
        PageRequest pageRequest = PageRequest.of(0, 25);

        Page<McpToolCallLog> page = mcpToolCallLogRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-workspace", pageRequest);

        assertThat(page.getContent()).extracting(McpToolCallLog::getMcpToolCallLogId)
                .containsExactly("jpa-mcp-log-2", "jpa-mcp-log-1", "jpa-mcp-log-old");
    }

    @Test
    void should_list_only_the_active_logs_of_the_connection_newest_first() {
        PageRequest pageRequest = PageRequest.of(0, 25);

        Page<McpToolCallLog> page = mcpToolCallLogRepository.findAllByOauthConnectionIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-connection", pageRequest);

        assertThat(page.getContent()).extracting(McpToolCallLog::getMcpToolCallLogId)
                .containsExactly("jpa-mcp-log-4", "jpa-mcp-log-2", "jpa-mcp-log-1", "jpa-mcp-log-old");
    }

    @Test
    void should_read_the_call_status_through_its_converter() {
        McpToolCallLog log = testEntityManager.find(McpToolCallLog.class, "jpa-mcp-log-4");

        assertThat(log.getCallStatus()).isEqualTo(McpToolCallStatus.FORBIDDEN);
    }

    @Test
    void should_summarize_every_workspace_by_tool_since_the_window_start_busiest_first() {
        List<McpToolCallLogRepository.McpToolUsageProjection> byTool = mcpToolCallLogRepository.summarizeByTool(WINDOW_START, null);

        assertThat(byTool.getFirst().getToolName()).isEqualTo("list_tasks");
        assertThat(byTool)
                .extracting(McpToolCallLogRepository.McpToolUsageProjection::getToolName,
                        McpToolCallLogRepository.McpToolUsageProjection::getCallCount,
                        McpToolCallLogRepository.McpToolUsageProjection::getErrorCount,
                        McpToolCallLogRepository.McpToolUsageProjection::getTotalDurationMs)
                .containsExactlyInAnyOrder(
                        tuple("list_tasks", 2L, 1L, 400L),
                        tuple("get_task", 1L, 0L, 0L),
                        tuple("update_task", 1L, 1L, 0L));
    }

    @Test
    void should_summarize_only_the_given_workspace() {
        List<McpToolCallLogRepository.McpToolUsageProjection> byTool = mcpToolCallLogRepository.summarizeByTool(WINDOW_START, "jpa-workspace");

        assertThat(byTool)
                .extracting(McpToolCallLogRepository.McpToolUsageProjection::getToolName,
                        McpToolCallLogRepository.McpToolUsageProjection::getCallCount,
                        McpToolCallLogRepository.McpToolUsageProjection::getErrorCount,
                        McpToolCallLogRepository.McpToolUsageProjection::getTotalDurationMs)
                .containsExactly(tuple("list_tasks", 2L, 1L, 400L));
    }

    @Test
    void should_delete_only_the_logs_older_than_the_cutoff() {
        int deleted = mcpToolCallLogRepository.deleteAllOlderThan(WINDOW_START);

        testEntityManager.clear();
        List<McpToolCallLog> remaining = mcpToolCallLogRepository.findAll();
        assertThat(deleted).isEqualTo(2);
        assertThat(remaining).extracting(McpToolCallLog::getMcpToolCallLogId)
                .containsExactlyInAnyOrder("jpa-mcp-log-1", "jpa-mcp-log-2", "jpa-mcp-log-3", "jpa-mcp-log-4");
    }
}
