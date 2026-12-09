package co.jinear.core.service.mcp.analytics;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.mcp.McpUsageDaily;
import co.jinear.core.repository.mcp.McpToolCallLogRepository;
import co.jinear.core.repository.mcp.McpUsageDailyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpRetentionServiceTest extends BaseTest {

    @Mock
    private McpToolCallLogRepository mcpToolCallLogRepository;

    @Mock
    private McpUsageDailyRepository mcpUsageDailyRepository;

    private McpProperties mcpProperties;

    private McpRetentionService mcpRetentionService;

    @BeforeEach
    void setUp() {
        mcpProperties = new McpProperties();
        mcpRetentionService = new McpRetentionService(mcpToolCallLogRepository, mcpUsageDailyRepository, mcpProperties);
    }

    @Test
    void should_skip_the_roll_up_when_yesterday_is_already_rolled_up() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        when(mcpUsageDailyRepository.existsByUsageDate(yesterday)).thenReturn(true);

        mcpRetentionService.rollUpYesterday();

        verifyNoInteractions(mcpToolCallLogRepository);
        verify(mcpUsageDailyRepository, never()).save(any(McpUsageDaily.class));
    }

    @Test
    void should_write_one_row_per_tool_for_yesterday_with_missing_counts_as_zero() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        List<McpToolCallLogRepository.McpToolUsageProjection> byTool = List.of(
                new McpToolUsageStub("list_tasks", 12L, 2L, 3400L),
                new McpToolUsageStub("get_task", 3L, null, null));
        when(mcpUsageDailyRepository.existsByUsageDate(yesterday)).thenReturn(false);
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), isNull())).thenReturn(byTool);

        mcpRetentionService.rollUpYesterday();

        ArgumentCaptor<McpUsageDaily> rowCaptor = ArgumentCaptor.forClass(McpUsageDaily.class);
        verify(mcpUsageDailyRepository, times(2)).save(rowCaptor.capture());
        assertThat(rowCaptor.getAllValues())
                .extracting(McpUsageDaily::getUsageDate, McpUsageDaily::getToolName, McpUsageDaily::getCallCount,
                        McpUsageDaily::getErrorCount, McpUsageDaily::getTotalDurationMs)
                .containsExactly(
                        tuple(yesterday, "list_tasks", 12L, 2L, 3400L),
                        tuple(yesterday, "get_task", 3L, 0L, 0L));
    }

    @Test
    void should_write_nothing_when_no_tool_was_called() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        when(mcpUsageDailyRepository.existsByUsageDate(yesterday)).thenReturn(false);
        when(mcpToolCallLogRepository.summarizeByTool(any(Date.class), isNull())).thenReturn(List.of());

        mcpRetentionService.rollUpYesterday();

        verify(mcpUsageDailyRepository, never()).save(any(McpUsageDaily.class));
    }

    @Test
    void should_prune_the_logs_older_than_the_retention_window() {
        mcpProperties.setLogRetentionDays(14);
        when(mcpToolCallLogRepository.deleteAllOlderThan(any(Date.class))).thenReturn(3);

        mcpRetentionService.pruneExpired();

        ArgumentCaptor<Date> cutoffCaptor = ArgumentCaptor.forClass(Date.class);
        verify(mcpToolCallLogRepository).deleteAllOlderThan(cutoffCaptor.capture());
        Instant expectedCutoff = Instant.now().minus(Duration.ofDays(14));
        assertThat(Duration.between(cutoffCaptor.getValue().toInstant(), expectedCutoff).abs()).isLessThan(Duration.ofMinutes(1));
        verifyNoInteractions(mcpUsageDailyRepository);
    }
}
