package co.jinear.core.service.mcp.analytics;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.mcp.McpAnalyticsDto;
import co.jinear.core.model.dto.mcp.McpDailyUsageDto;
import co.jinear.core.model.dto.mcp.McpToolUsageDto;
import co.jinear.core.model.entity.mcp.McpUsageDaily;
import co.jinear.core.repository.mcp.McpToolCallLogRepository;
import co.jinear.core.repository.mcp.McpUsageDailyRepository;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpAnalyticsServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final int WINDOW_DAYS = 30;

    @Mock
    private McpToolCallLogRepository mcpToolCallLogRepository;

    @Mock
    private McpUsageDailyRepository mcpUsageDailyRepository;

    @Mock
    private OauthConnectionService oauthConnectionService;

    private McpAnalyticsService mcpAnalyticsService;

    @BeforeEach
    void setUp() {
        mcpAnalyticsService = new McpAnalyticsService(mcpToolCallLogRepository, mcpUsageDailyRepository, oauthConnectionService);
    }

    @Test
    void should_sum_the_calls_and_errors_and_rank_the_ten_busiest_tools() {
        List<McpToolCallLogRepository.McpToolUsageProjection> byTool = new ArrayList<>();
        for (int index = 1; index <= 11; index++) {
            McpToolUsageStub usage = new McpToolUsageStub("tool_" + index, (long) index, 1L, index * 100L);
            byTool.add(usage);
        }
        LocalDate dailyFrom = LocalDate.now().minusDays(WINDOW_DAYS);
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), eq(WORKSPACE_ID))).thenReturn(byTool);
        when(mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndWorkspaceIdAndPassiveIdIsNull(dailyFrom, WORKSPACE_ID)).thenReturn(List.of());

        McpAnalyticsDto analytics = mcpAnalyticsService.summarize(WORKSPACE_ID, WINDOW_DAYS);

        assertThat(analytics.getWindowDays()).isEqualTo(WINDOW_DAYS);
        assertThat(analytics.getTotalCalls()).isEqualTo(66L);
        assertThat(analytics.getErrorCalls()).isEqualTo(11L);
        assertThat(analytics.getTopTools()).hasSize(10);
        assertThat(analytics.getTopTools()).extracting(McpToolUsageDto::getToolName).startsWith("tool_11", "tool_10").doesNotContain("tool_1");
        assertThat(analytics.getTopTools().getFirst().getAverageDurationMs()).isEqualTo(100L);
        assertThat(analytics.getDaily()).isEmpty();
    }

    @Test
    void should_leave_active_connections_out_of_a_workspace_summary() {
        LocalDate dailyFrom = LocalDate.now().minusDays(WINDOW_DAYS);
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), eq(WORKSPACE_ID))).thenReturn(List.of());
        when(mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndWorkspaceIdAndPassiveIdIsNull(dailyFrom, WORKSPACE_ID)).thenReturn(List.of());

        McpAnalyticsDto analytics = mcpAnalyticsService.summarize(WORKSPACE_ID, WINDOW_DAYS);

        assertThat(analytics.getActiveConnections()).isNull();
        assertThat(analytics.getTotalCalls()).isZero();
        assertThat(analytics.getTopTools()).isEmpty();
        verifyNoInteractions(oauthConnectionService);
    }

    @Test
    void should_count_active_connections_and_read_every_daily_row_for_the_whole_instance() {
        LocalDate dailyFrom = LocalDate.now().minusDays(WINDOW_DAYS);
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), isNull())).thenReturn(List.of());
        when(oauthConnectionService.countActive()).thenReturn(4L);
        when(mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndPassiveIdIsNull(dailyFrom)).thenReturn(List.of());

        McpAnalyticsDto analytics = mcpAnalyticsService.summarize(null, WINDOW_DAYS);

        assertThat(analytics.getActiveConnections()).isEqualTo(4L);
    }

    @Test
    void should_start_the_tool_summary_at_the_beginning_of_the_window() {
        LocalDate dailyFrom = LocalDate.now().minusDays(7);
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), eq(WORKSPACE_ID))).thenReturn(List.of());
        when(mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndWorkspaceIdAndPassiveIdIsNull(dailyFrom, WORKSPACE_ID)).thenReturn(List.of());

        mcpAnalyticsService.summarize(WORKSPACE_ID, 7);

        ArgumentCaptor<Date> fromCaptor = ArgumentCaptor.forClass(Date.class);
        verify(mcpToolCallLogRepository).summarizeByTool(fromCaptor.capture(), eq(WORKSPACE_ID));
        Instant expectedFrom = Instant.now().minus(Duration.ofDays(7));
        assertThat(Duration.between(fromCaptor.getValue().toInstant(), expectedFrom).abs()).isLessThan(Duration.ofMinutes(1));
    }

    @Test
    void should_merge_the_daily_rows_of_each_date_in_date_order() {
        LocalDate dailyFrom = LocalDate.now().minusDays(WINDOW_DAYS);
        LocalDate firstDay = LocalDate.of(2026, 11, 1);
        LocalDate secondDay = LocalDate.of(2026, 11, 2);
        List<McpUsageDaily> rows = List.of(
                daily(secondDay, 5L, 1L),
                daily(firstDay, 3L, null),
                daily(secondDay, 2L, 2L),
                daily(firstDay, null, 1L));
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), isNull())).thenReturn(List.of());
        when(oauthConnectionService.countActive()).thenReturn(0L);
        when(mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndPassiveIdIsNull(dailyFrom)).thenReturn(rows);

        McpAnalyticsDto analytics = mcpAnalyticsService.summarize(null, WINDOW_DAYS);

        assertThat(analytics.getDaily())
                .extracting(McpDailyUsageDto::getDate, McpDailyUsageDto::getCallCount, McpDailyUsageDto::getErrorCount)
                .containsExactly(tuple("2026-11-01", 3L, 1L), tuple("2026-11-02", 7L, 3L));
    }

    @Test
    void should_report_a_zero_average_for_a_tool_without_calls_or_duration() {
        LocalDate dailyFrom = LocalDate.now().minusDays(WINDOW_DAYS);
        List<McpToolCallLogRepository.McpToolUsageProjection> byTool = List.of(new McpToolUsageStub("list_tasks", 0L, 0L, null));
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), eq(WORKSPACE_ID))).thenReturn(byTool);
        when(mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndWorkspaceIdAndPassiveIdIsNull(dailyFrom, WORKSPACE_ID)).thenReturn(List.of());

        McpAnalyticsDto analytics = mcpAnalyticsService.summarize(WORKSPACE_ID, WINDOW_DAYS);

        assertThat(analytics.getTopTools()).extracting(McpToolUsageDto::getAverageDurationMs).containsExactly(0L);
    }

    private McpUsageDaily daily(LocalDate usageDate, Long callCount, Long errorCount) {
        McpUsageDaily row = new McpUsageDaily();
        row.setUsageDate(usageDate);
        row.setToolName("list_tasks");
        row.setCallCount(callCount);
        row.setErrorCount(errorCount);
        return row;
    }
}
