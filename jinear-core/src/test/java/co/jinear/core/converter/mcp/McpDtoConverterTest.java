package co.jinear.core.converter.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.mcp.McpToolCallLogDto;
import co.jinear.core.model.entity.mcp.McpToolCallLog;
import co.jinear.core.model.enumtype.mcp.McpToolCallStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class McpDtoConverterTest extends BaseTest {

    private McpDtoConverter mcpDtoConverter;

    @BeforeEach
    void setUp() {
        mcpDtoConverter = new McpDtoConverter();
    }

    @Test
    void should_copy_every_column_of_the_tool_call_log() {
        Date createdDate = Date.from(Instant.parse("2026-11-01T09:30:00Z"));
        McpToolCallLog entity = new McpToolCallLog();
        entity.setMcpToolCallLogId("log-1");
        entity.setOauthConnectionId("connection-1");
        entity.setAccountId("account-1");
        entity.setWorkspaceId("workspace-1");
        entity.setClientId("https://claude.ai/client.json");
        entity.setToolName("list_tasks");
        entity.setCallStatus(McpToolCallStatus.TOOL_ERROR);
        entity.setErrorCode("invalid_argument");
        entity.setDurationMs(120L);
        entity.setResponseBytes(2048);
        entity.setCreatedDate(createdDate);

        McpToolCallLogDto dto = mcpDtoConverter.convert(entity);

        assertThat(dto.getMcpToolCallLogId()).isEqualTo("log-1");
        assertThat(dto.getOauthConnectionId()).isEqualTo("connection-1");
        assertThat(dto.getAccountId()).isEqualTo("account-1");
        assertThat(dto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(dto.getClientId()).isEqualTo("https://claude.ai/client.json");
        assertThat(dto.getToolName()).isEqualTo("list_tasks");
        assertThat(dto.getCallStatus()).isEqualTo(McpToolCallStatus.TOOL_ERROR);
        assertThat(dto.getErrorCode()).isEqualTo("invalid_argument");
        assertThat(dto.getDurationMs()).isEqualTo(120L);
        assertThat(dto.getResponseBytes()).isEqualTo(2048);
        assertThat(dto.getCreatedDate()).isEqualTo(createdDate);
    }
}
