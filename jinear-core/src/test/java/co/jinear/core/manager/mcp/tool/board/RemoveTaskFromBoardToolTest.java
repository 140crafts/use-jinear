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
import co.jinear.core.model.mcp.view.McpTaskBoardEntryAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RemoveTaskFromBoardToolTest extends BaseTest {

    private static final String TASK_BOARD_ENTRY_ID = "entry-1";

    @Mock
    private TaskBoardEntryManager taskBoardEntryManager;

    private RemoveTaskFromBoardTool removeTaskFromBoardTool;

    @BeforeEach
    void setUp() {
        removeTaskFromBoardTool = new RemoveTaskFromBoardTool(taskBoardEntryManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = removeTaskFromBoardTool.definition();

        assertThat(definition.getName()).isEqualTo("remove_task_from_board");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_delete_board_entry_and_acknowledge_it() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskBoardEntryId":"entry-1"}
                """);

        McpToolResult result = removeTaskFromBoardTool.call(context, arguments);

        verify(taskBoardEntryManager).deleteTaskBoardEntry(TASK_BOARD_ENTRY_ID);
        McpTaskBoardEntryAcknowledgementView view = (McpTaskBoardEntryAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskBoardEntryId()).isEqualTo(TASK_BOARD_ENTRY_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_board_entry_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> removeTaskFromBoardTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskBoardEntryId");
                });

        verifyNoInteractions(taskBoardEntryManager);
    }
}
