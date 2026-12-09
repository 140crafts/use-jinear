package co.jinear.core.service.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpDtoConverter;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.mcp.McpToolCallLogDto;
import co.jinear.core.model.entity.mcp.McpToolCallLog;
import co.jinear.core.repository.mcp.McpToolCallLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class McpToolCallLogListingServiceTest extends BaseTest {

    private static final int PAGE_SIZE = 25;

    @Mock
    private McpToolCallLogRepository mcpToolCallLogRepository;

    @Mock
    private McpDtoConverter mcpDtoConverter;

    private McpToolCallLogListingService mcpToolCallLogListingService;

    @BeforeEach
    void setUp() {
        mcpToolCallLogListingService = new McpToolCallLogListingService(mcpToolCallLogRepository, mcpDtoConverter);
    }

    @Test
    void should_list_every_log_newest_first_in_pages_of_twenty_five() {
        PageRequest pageRequest = PageRequest.of(2, PAGE_SIZE);
        McpToolCallLog log = new McpToolCallLog();
        McpToolCallLogDto dto = new McpToolCallLogDto();
        Page<McpToolCallLog> page = new PageImpl<>(List.of(log), pageRequest, 51);
        when(mcpToolCallLogRepository.findAllByPassiveIdIsNullOrderByCreatedDateDesc(pageRequest)).thenReturn(page);
        when(mcpDtoConverter.convert(log)).thenReturn(dto);

        PageDto<McpToolCallLogDto> result = mcpToolCallLogListingService.listAll(2);

        assertThat(result.getContent()).containsExactly(dto);
        assertThat(result.getTotalElements()).isEqualTo(51);
        assertThat(result.getNumber()).isEqualTo(2);
    }

    @Test
    void should_list_the_logs_of_one_workspace_newest_first() {
        PageRequest pageRequest = PageRequest.of(0, PAGE_SIZE);
        McpToolCallLog log = new McpToolCallLog();
        McpToolCallLogDto dto = new McpToolCallLogDto();
        Page<McpToolCallLog> page = new PageImpl<>(List.of(log), pageRequest, 1);
        when(mcpToolCallLogRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateDesc("workspace-1", pageRequest)).thenReturn(page);
        when(mcpDtoConverter.convert(log)).thenReturn(dto);

        PageDto<McpToolCallLogDto> result = mcpToolCallLogListingService.listForWorkspace("workspace-1", 0);

        assertThat(result.getContent()).containsExactly(dto);
    }
}
