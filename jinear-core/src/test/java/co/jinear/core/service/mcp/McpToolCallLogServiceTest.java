package co.jinear.core.service.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.mcp.McpToolCallLog;
import co.jinear.core.model.enumtype.mcp.McpToolCallStatus;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.repository.mcp.McpToolCallLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class McpToolCallLogServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String CONNECTION_ID = "connection-1";
    private static final String CLIENT_ID = "https://claude.ai/client.json";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private McpToolCallLogRepository mcpToolCallLogRepository;

    private McpToolCallLogService mcpToolCallLogService;

    @BeforeEach
    void setUp() {
        mcpToolCallLogService = new McpToolCallLogService(mcpToolCallLogRepository);
    }

    @Test
    void should_record_a_successful_call_with_the_caller_and_its_workspace() {
        McpToolContext context = context();

        mcpToolCallLogService.recordOutcome(context, "list_tasks", false, null, 120L, 2048);

        McpToolCallLog saved = savedLog();
        assertThat(saved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getOauthConnectionId()).isEqualTo(CONNECTION_ID);
        assertThat(saved.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(saved.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(saved.getToolName()).isEqualTo("list_tasks");
        assertThat(saved.getCallStatus()).isEqualTo(McpToolCallStatus.OK);
        assertThat(saved.getErrorCode()).isNull();
        assertThat(saved.getDurationMs()).isEqualTo(120L);
        assertThat(saved.getResponseBytes()).isEqualTo(2048);
    }

    @Test
    void should_record_a_tool_error_with_its_code() {
        McpToolContext context = context();

        mcpToolCallLogService.recordOutcome(context, "get_task", true, "invalid_argument", 15L, 0);

        McpToolCallLog saved = savedLog();
        assertThat(saved.getCallStatus()).isEqualTo(McpToolCallStatus.TOOL_ERROR);
        assertThat(saved.getErrorCode()).isEqualTo("invalid_argument");
    }

    @Test
    void should_record_a_failure_as_server_error_named_after_the_exception() {
        McpToolContext context = context();
        IllegalStateException exception = new IllegalStateException("database is on fire");

        mcpToolCallLogService.recordFailure(context, "explodes", exception, 40L);

        McpToolCallLog saved = savedLog();
        assertThat(saved.getCallStatus()).isEqualTo(McpToolCallStatus.SERVER_ERROR);
        assertThat(saved.getErrorCode()).isEqualTo("IllegalStateException");
        assertThat(saved.getDurationMs()).isEqualTo(40L);
        assertThat(saved.getResponseBytes()).isZero();
    }

    @Test
    void should_record_a_rejection_without_workspace_or_duration() {
        mcpToolCallLogService.recordRejection(ACCOUNT_ID, CONNECTION_ID, CLIENT_ID, "update_task", McpToolCallStatus.FORBIDDEN);

        McpToolCallLog saved = savedLog();
        assertThat(saved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getOauthConnectionId()).isEqualTo(CONNECTION_ID);
        assertThat(saved.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(saved.getToolName()).isEqualTo("update_task");
        assertThat(saved.getCallStatus()).isEqualTo(McpToolCallStatus.FORBIDDEN);
        assertThat(saved.getWorkspaceId()).isNull();
        assertThat(saved.getDurationMs()).isZero();
    }

    @Test
    void should_record_a_call_without_context_as_anonymous() {
        mcpToolCallLogService.recordOutcome(null, "public_ping", false, null, 1L, 10);

        McpToolCallLog saved = savedLog();
        assertThat(saved.getAccountId()).isNull();
        assertThat(saved.getOauthConnectionId()).isNull();
        assertThat(saved.getWorkspaceId()).isNull();
        assertThat(saved.getToolName()).isEqualTo("public_ping");
    }

    @Test
    void should_swallow_a_failure_to_write_the_log() {
        McpToolContext context = context();
        when(mcpToolCallLogRepository.save(any(McpToolCallLog.class))).thenThrow(new IllegalStateException("connection lost"));

        assertThatCode(() -> mcpToolCallLogService.recordOutcome(context, "list_tasks", false, null, 1L, 1))
                .doesNotThrowAnyException();
    }

    private McpToolContext context() {
        McpToolContext context = McpToolContext.builder()
                .accountId(ACCOUNT_ID)
                .connectionId(CONNECTION_ID)
                .clientId(CLIENT_ID)
                .scopes(Set.of("tasks:read"))
                .build();
        context.setWorkspaceId(WORKSPACE_ID);
        return context;
    }

    private McpToolCallLog savedLog() {
        ArgumentCaptor<McpToolCallLog> captor = ArgumentCaptor.forClass(McpToolCallLog.class);
        verify(mcpToolCallLogRepository).save(captor.capture());
        return captor.getValue();
    }
}
