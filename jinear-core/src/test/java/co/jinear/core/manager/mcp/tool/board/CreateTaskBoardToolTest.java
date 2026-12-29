package co.jinear.core.manager.mcp.tool.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskBoardManager;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpBoardEnvelopeView;
import co.jinear.core.model.mcp.view.McpBoardView;
import co.jinear.core.model.request.task.TaskBoardInitializeRequest;
import co.jinear.core.model.response.task.TaskBoardResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateTaskBoardToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_BOARD_ID = "board-1";
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-12-20T10:00:00Z");

    @Mock
    private TaskBoardManager taskBoardManager;

    private CreateTaskBoardTool createTaskBoardTool;

    @BeforeEach
    void setUp() {
        createTaskBoardTool = new CreateTaskBoardTool(taskBoardManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = createTaskBoardTool.definition();

        assertThat(definition.getName()).isEqualTo("create_task_board");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isDestructiveHint()).isFalse();
    }

    @Test
    void should_create_board_and_return_it() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setTaskBoardId(TASK_BOARD_ID);
        taskBoardDto.setWorkspaceId(WORKSPACE_ID);
        taskBoardDto.setProjectId(PROJECT_ID);
        taskBoardDto.setTitle("Sprint 14");
        taskBoardDto.setState(TaskBoardStateType.OPEN);
        taskBoardDto.setDueDate(DUE_DATE);
        TaskBoardResponse taskBoardResponse = new TaskBoardResponse();
        taskBoardResponse.setTaskBoardDto(taskBoardDto);
        when(taskBoardManager.initializeTaskBoard(any(TaskBoardInitializeRequest.class))).thenReturn(taskBoardResponse);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1","title":"Sprint 14","dueDate":"2026-12-20T10:00:00Z"}
                """);

        McpToolResult result = createTaskBoardTool.call(context, arguments);

        ArgumentCaptor<TaskBoardInitializeRequest> requestCaptor = ArgumentCaptor.forClass(TaskBoardInitializeRequest.class);
        verify(taskBoardManager).initializeTaskBoard(requestCaptor.capture());
        TaskBoardInitializeRequest request = requestCaptor.getValue();
        assertThat(request.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(request.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(request.getTitle()).isEqualTo("Sprint 14");
        assertThat(request.getDueDate().toInstant()).isEqualTo(DUE_DATE.toInstant());
        McpBoardView board = ((McpBoardEnvelopeView) result.getStructuredContent()).getBoard();
        assertThat(board.getTaskBoardId()).isEqualTo(TASK_BOARD_ID);
        assertThat(board.getTitle()).isEqualTo("Sprint 14");
        assertThat(board.getState()).isEqualTo("OPEN");
        assertThat(board.getDueDate()).isEqualTo("2026-12-20T10:00:00Z");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_title_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1"}
                """);

        assertThatThrownBy(() -> createTaskBoardTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("title");
                });

        verifyNoInteractions(taskBoardManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_due_date_is_not_a_date() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1","title":"Sprint 14","dueDate":"next friday"}
                """);

        assertThatThrownBy(() -> createTaskBoardTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.zoned-date-format");
                    assertThat(exception.getArguments()).containsExactly("dueDate", "next friday");
                });

        verifyNoInteractions(taskBoardManager);
    }
}
