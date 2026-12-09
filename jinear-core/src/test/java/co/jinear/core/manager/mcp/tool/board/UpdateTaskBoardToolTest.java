package co.jinear.core.manager.mcp.tool.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskBoardManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskBoardAcknowledgementView;
import co.jinear.core.model.request.task.TaskBoardUpdateColorRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateDueDateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateStateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateTitleRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class UpdateTaskBoardToolTest extends BaseTest {

    private static final String TASK_BOARD_ID = "board-1";

    @Mock
    private TaskBoardManager taskBoardManager;

    private UpdateTaskBoardTool updateTaskBoardTool;

    @BeforeEach
    void setUp() {
        updateTaskBoardTool = new UpdateTaskBoardTool(taskBoardManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = updateTaskBoardTool.definition();

        assertThat(definition.getName()).isEqualTo("update_task_board");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_call_one_update_per_supplied_field() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":"board-1","title":"Sprint 2","state":"CLOSED"}
                """);

        McpToolResult result = updateTaskBoardTool.call(context, arguments);

        ArgumentCaptor<TaskBoardUpdateTitleRequest> titleCaptor = ArgumentCaptor.forClass(TaskBoardUpdateTitleRequest.class);
        verify(taskBoardManager).updateTitle(titleCaptor.capture());
        assertThat(titleCaptor.getValue().getTaskBoardId()).isEqualTo(TASK_BOARD_ID);
        assertThat(titleCaptor.getValue().getTitle()).isEqualTo("Sprint 2");
        ArgumentCaptor<TaskBoardUpdateStateRequest> stateCaptor = ArgumentCaptor.forClass(TaskBoardUpdateStateRequest.class);
        verify(taskBoardManager).updateState(stateCaptor.capture());
        assertThat(stateCaptor.getValue().getState()).isEqualTo(TaskBoardStateType.CLOSED);
        verify(taskBoardManager, never()).updateDueDate(any());
        verify(taskBoardManager, never()).updateColor(any());
        McpTaskBoardAcknowledgementView view = (McpTaskBoardAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskBoardId()).isEqualTo(TASK_BOARD_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_update_due_date_and_color() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":"board-1","dueDate":"2026-12-01T09:00:00Z","color":"FF6600"}
                """);

        McpToolResult result = updateTaskBoardTool.call(context, arguments);

        ArgumentCaptor<TaskBoardUpdateDueDateRequest> dueDateCaptor = ArgumentCaptor.forClass(TaskBoardUpdateDueDateRequest.class);
        verify(taskBoardManager).updateDueDate(dueDateCaptor.capture());
        assertThat(dueDateCaptor.getValue().getDueDate().toInstant()).isEqualTo(Instant.parse("2026-12-01T09:00:00Z"));
        ArgumentCaptor<TaskBoardUpdateColorRequest> colorCaptor = ArgumentCaptor.forClass(TaskBoardUpdateColorRequest.class);
        verify(taskBoardManager).updateColor(colorCaptor.capture());
        assertThat(colorCaptor.getValue().getColor()).isEqualTo("FF6600");
        verify(taskBoardManager, never()).updateTitle(any());
        verify(taskBoardManager, never()).updateState(any());
        assertThat(result.isError()).isFalse();
    }

    @Test
    void should_clear_due_date_with_the_clear_flag() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":"board-1","clearDueDate":true}
                """);

        McpToolResult result = updateTaskBoardTool.call(context, arguments);

        ArgumentCaptor<TaskBoardUpdateDueDateRequest> dueDateCaptor = ArgumentCaptor.forClass(TaskBoardUpdateDueDateRequest.class);
        verify(taskBoardManager).updateDueDate(dueDateCaptor.capture());
        assertThat(dueDateCaptor.getValue().getDueDate()).isNull();
        assertThat(result.isError()).isFalse();
    }

    @Test
    void should_refuse_a_due_date_together_with_the_clear_flag() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":"board-1","dueDate":"2026-12-01","clearDueDate":true}
                """);

        McpToolResult result = updateTaskBoardTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.task-board.due-date-conflict");
        verifyNoInteractions(taskBoardManager);
    }

    @Test
    void should_return_error_when_no_field_is_supplied() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":"board-1","clearDueDate":false}
                """);

        McpToolResult result = updateTaskBoardTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.task-board.nothing-to-update");
        verifyNoInteractions(taskBoardManager);
    }
}
