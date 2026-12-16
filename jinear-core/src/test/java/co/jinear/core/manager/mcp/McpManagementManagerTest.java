package co.jinear.core.manager.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.mcp.McpDisabledException;
import co.jinear.core.manager.mcp.tool.McpTestTools;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolRegistry;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.mcp.McpAnalyticsDto;
import co.jinear.core.model.dto.mcp.McpServerInfoDto;
import co.jinear.core.model.dto.mcp.McpToolCallLogDto;
import co.jinear.core.model.mcp.McpToolDescriptor;
import co.jinear.core.model.response.mcp.McpAnalyticsResponse;
import co.jinear.core.model.response.mcp.McpServerInfoResponse;
import co.jinear.core.model.response.mcp.McpToolCallLogListingResponse;
import co.jinear.core.model.response.mcp.McpToolManifestResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.mcp.McpServerInfoService;
import co.jinear.core.service.mcp.McpToolCallLogListingService;
import co.jinear.core.service.mcp.analytics.McpAnalyticsService;
import co.jinear.core.validator.mcp.McpEnabledValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpManagementManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final int DEFAULT_WINDOW_DAYS = 30;

    @Mock
    private McpAnalyticsService mcpAnalyticsService;

    @Mock
    private McpServerInfoService mcpServerInfoService;

    @Mock
    private McpToolCallLogListingService mcpToolCallLogListingService;

    @Mock
    private McpEnabledValidator mcpEnabledValidator;

    @Mock
    private SessionInfoService sessionInfoService;

    @Mock
    private WorkspaceValidator workspaceValidator;

    private McpManagementManager mcpManagementManager;

    @BeforeEach
    void setUp() {
        List<McpTool> tools = List.of(McpTestTools.writeTool(), McpTestTools.readTool());
        McpToolRegistry mcpToolRegistry = new McpToolRegistry(tools);
        mcpManagementManager = new McpManagementManager(mcpAnalyticsService, mcpServerInfoService, mcpToolCallLogListingService,
                mcpToolRegistry, mcpEnabledValidator, sessionInfoService, workspaceValidator);
    }

    @Test
    void should_wrap_the_server_info() {
        McpServerInfoDto serverInfo = new McpServerInfoDto();
        serverInfo.setEnabled(true);
        when(mcpServerInfoService.retrieveServerInfo()).thenReturn(serverInfo);

        McpServerInfoResponse response = mcpManagementManager.retrieveServerInfo();

        assertThat(response.getMcpServerInfoDto()).isSameAs(serverInfo);
        verifyNoInteractions(mcpEnabledValidator, sessionInfoService, workspaceValidator);
    }

    @Test
    void should_publish_the_tools_and_their_scopes_in_the_manifest() {
        McpToolManifestResponse response = mcpManagementManager.retrieveToolManifest();

        assertThat(response.getTools()).extracting(McpToolDescriptor::getName).containsExactly("read_something", "write_something");
        assertThat(response.getScopes()).containsExactly(
                entry("read_something", List.of("tasks:read")),
                entry("write_something", List.of("tasks:write")));
    }

    @Test
    void should_refuse_the_manifest_when_mcp_is_disabled() {
        doThrow(new McpDisabledException()).when(mcpEnabledValidator).validateMcpIsEnabled();

        assertThatThrownBy(() -> mcpManagementManager.retrieveToolManifest()).isInstanceOf(McpDisabledException.class);
    }

    @Test
    void should_list_the_workspace_logs_after_the_admin_check() {
        PageDto<McpToolCallLogDto> page = new PageDto<>(Page.empty());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(mcpToolCallLogListingService.listForWorkspace(WORKSPACE_ID, 2)).thenReturn(page);

        McpToolCallLogListingResponse response = mcpManagementManager.listWorkspaceLogs(WORKSPACE_ID, 2);

        assertThat(response.getMcpToolCallLogDtoPage()).isSameAs(page);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, mcpToolCallLogListingService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(mcpToolCallLogListingService).listForWorkspace(WORKSPACE_ID, 2);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_the_workspace_logs_when_the_account_is_not_an_admin() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> mcpManagementManager.listWorkspaceLogs(WORKSPACE_ID, 0)).isInstanceOf(NoAccessException.class);

        verifyNoInteractions(mcpToolCallLogListingService);
    }

    @Test
    void should_summarize_the_last_thirty_days_of_the_workspace_after_the_admin_check() {
        McpAnalyticsDto analytics = new McpAnalyticsDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(mcpAnalyticsService.summarize(WORKSPACE_ID, DEFAULT_WINDOW_DAYS)).thenReturn(analytics);

        McpAnalyticsResponse response = mcpManagementManager.workspaceAnalytics(WORKSPACE_ID);

        assertThat(response.getMcpAnalyticsDto()).isSameAs(analytics);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, mcpAnalyticsService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(mcpAnalyticsService).summarize(WORKSPACE_ID, DEFAULT_WINDOW_DAYS);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_the_workspace_analytics_when_the_account_is_not_an_admin() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> mcpManagementManager.workspaceAnalytics(WORKSPACE_ID)).isInstanceOf(NoAccessException.class);

        verifyNoInteractions(mcpAnalyticsService);
    }
}
