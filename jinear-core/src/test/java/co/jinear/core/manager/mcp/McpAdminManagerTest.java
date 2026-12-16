package co.jinear.core.manager.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.mcp.McpAnalyticsDto;
import co.jinear.core.model.dto.mcp.McpToolCallLogDto;
import co.jinear.core.model.response.mcp.McpAnalyticsResponse;
import co.jinear.core.model.response.mcp.McpToolCallLogListingResponse;
import co.jinear.core.service.mcp.McpToolCallLogListingService;
import co.jinear.core.service.mcp.analytics.McpAnalyticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpAdminManagerTest extends BaseTest {

    private static final int DEFAULT_WINDOW_DAYS = 30;

    @Mock
    private McpAnalyticsService mcpAnalyticsService;

    @Mock
    private McpToolCallLogListingService mcpToolCallLogListingService;

    private McpAdminManager mcpAdminManager;

    @BeforeEach
    void setUp() {
        mcpAdminManager = new McpAdminManager(mcpAnalyticsService, mcpToolCallLogListingService);
    }

    @Test
    void should_summarize_the_last_thirty_days_of_the_whole_instance() {
        McpAnalyticsDto analytics = new McpAnalyticsDto();
        when(mcpAnalyticsService.summarize(null, DEFAULT_WINDOW_DAYS)).thenReturn(analytics);

        McpAnalyticsResponse response = mcpAdminManager.analytics();

        assertThat(response.getMcpAnalyticsDto()).isSameAs(analytics);
        verifyNoInteractions(mcpToolCallLogListingService);
    }

    @Test
    void should_list_the_logs_of_the_whole_instance_for_the_page() {
        PageDto<McpToolCallLogDto> page = new PageDto<>(Page.empty());
        when(mcpToolCallLogListingService.listAll(3)).thenReturn(page);

        McpToolCallLogListingResponse response = mcpAdminManager.listLogs(3);

        assertThat(response.getMcpToolCallLogDtoPage()).isSameAs(page);
        verifyNoInteractions(mcpAnalyticsService);
    }
}
