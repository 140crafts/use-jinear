package co.jinear.core.manager.mcp.tool.checklist;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskChecklistManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpChecklistAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class DeleteTaskChecklistToolTest extends BaseTest {

    private static final String CHECKLIST_ID = "checklist-1";

    @Mock
    private TaskChecklistManager taskChecklistManager;

    private DeleteTaskChecklistTool deleteTaskChecklistTool;

    @BeforeEach
    void setUp() {
        deleteTaskChecklistTool = new DeleteTaskChecklistTool(taskChecklistManager);
    }

    @Test
    void should_declare_a_destructive_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = deleteTaskChecklistTool.definition();

        assertThat(definition.getName()).isEqualTo("delete_task_checklist");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isDestructiveHint()).isTrue();
    }

    @Test
    void should_passivize_checklist_and_acknowledge_it() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistId":"checklist-1"}
                """);

        McpToolResult result = deleteTaskChecklistTool.call(context, arguments);

        verify(taskChecklistManager).passivizeChecklist(CHECKLIST_ID);
        McpChecklistAcknowledgementView view = (McpChecklistAcknowledgementView) result.getStructuredContent();
        assertThat(view.getChecklistId()).isEqualTo(CHECKLIST_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_checklist_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> deleteTaskChecklistTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("checklistId");
                });

        verifyNoInteractions(taskChecklistManager);
    }
}
