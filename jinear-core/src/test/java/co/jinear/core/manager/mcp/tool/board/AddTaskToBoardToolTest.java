package co.jinear.core.manager.mcp.tool.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskBoardEntryManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskBoardAcknowledgementView;
import co.jinear.core.model.request.task.TaskBoardEntryInitializeRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AddTaskToBoardToolTest extends BaseTest {

    private static final String TASK_BOARD_ID = "board-1";
    private static final String TASK_ID = "task-1";
    private static final String ARGUMENT_CONSTRAINT_ERROR = "mcp.error.argument.constraint";

    @Mock
    private TaskBoardEntryManager taskBoardEntryManager;

    private AddTaskToBoardTool addTaskToBoardTool;

    @BeforeEach
    void setUp() {
        addTaskToBoardTool = new AddTaskToBoardTool(taskBoardEntryManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = addTaskToBoardTool.definition();

        assertThat(definition.getName()).isEqualTo("add_task_to_board");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_add_task_to_board_and_acknowledge_the_board() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":"board-1","taskId":"task-1"}
                """);

        McpToolResult result = addTaskToBoardTool.call(context, arguments);

        ArgumentCaptor<TaskBoardEntryInitializeRequest> requestCaptor = ArgumentCaptor.forClass(TaskBoardEntryInitializeRequest.class);
        verify(taskBoardEntryManager).initializeTaskBoardEntry(requestCaptor.capture());
        TaskBoardEntryInitializeRequest request = requestCaptor.getValue();
        assertThat(request.getTaskBoardId()).isEqualTo(TASK_BOARD_ID);
        assertThat(request.getTaskId()).isEqualTo(TASK_ID);
        McpTaskBoardAcknowledgementView view = (McpTaskBoardAcknowledgementView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(view.getTaskBoardId()).isEqualTo(TASK_BOARD_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":"board-1"}
                """);

        assertThatThrownBy(() -> addTaskToBoardTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo(ARGUMENT_CONSTRAINT_ERROR);
                    assertThat(exception.getArguments()[0]).isEqualTo("taskId");
                });

        verifyNoInteractions(taskBoardEntryManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_board_id_is_blank() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardId":" ","taskId":"task-1"}
                """);

        assertThatThrownBy(() -> addTaskToBoardTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo(ARGUMENT_CONSTRAINT_ERROR);
                    assertThat(exception.getArguments()[0]).isEqualTo("taskBoardId");
                });

        verifyNoInteractions(taskBoardEntryManager);
    }
}
