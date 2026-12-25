package co.jinear.core.manager.mcp.tool.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskBoardListingManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpBoardView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.response.task.TaskBoardListingPaginatedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListTaskBoardsToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private TaskBoardListingManager taskBoardListingManager;

    private ListTaskBoardsTool listTaskBoardsTool;

    @BeforeEach
    void setUp() {
        listTaskBoardsTool = new ListTaskBoardsTool(taskBoardListingManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = listTaskBoardsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_task_boards");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_requested_page_of_project_boards() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setTaskBoardId("board-1");
        taskBoardDto.setProjectId(PROJECT_ID);
        taskBoardDto.setTitle("Sprint 14");
        taskBoardDto.setState(TaskBoardStateType.CLOSED);
        PageImpl<TaskBoardDto> taskBoardPage = new PageImpl<>(List.of(taskBoardDto), PageRequest.of(2, 20), 41);
        TaskBoardListingPaginatedResponse response = new TaskBoardListingPaginatedResponse();
        response.setTaskListDetailedDtoPageDto(new PageDto<>(taskBoardPage));
        when(taskBoardListingManager.retrieveAllByProject(WORKSPACE_ID, PROJECT_ID, 2)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1","page":2}
                """);

        McpToolResult result = listTaskBoardsTool.call(context, arguments);

        McpPageView<McpBoardView> view = (McpPageView<McpBoardView>) result.getStructuredContent();
        assertThat(view.getItems()).extracting(McpBoardView::getTaskBoardId).containsExactly("board-1");
        assertThat(view.getItems()).extracting(McpBoardView::getState).containsExactly("CLOSED");
        assertThat(view.getPage()).isEqualTo(2);
        assertThat(view.getTotalElements()).isEqualTo(41L);
        assertThat(view.isHasNext()).isFalse();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_page_is_negative() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1","page":-1}
                """);

        assertThatThrownBy(() -> listTaskBoardsTool.call(context, arguments))
                .isInstanceOf(McpToolException.class)
                .hasMessage("mcp.error.argument.page");

        verifyNoInteractions(taskBoardListingManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_project_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        assertThatThrownBy(() -> listTaskBoardsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("projectId");
                });

        verifyNoInteractions(taskBoardListingManager);
    }
}
