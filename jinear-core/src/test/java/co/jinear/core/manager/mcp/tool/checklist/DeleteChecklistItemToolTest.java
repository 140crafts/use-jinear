package co.jinear.core.manager.mcp.tool.checklist;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskChecklistItemManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpChecklistItemAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class DeleteChecklistItemToolTest extends BaseTest {

    private static final String CHECKLIST_ITEM_ID = "item-1";

    @Mock
    private TaskChecklistItemManager taskChecklistItemManager;

    private DeleteChecklistItemTool deleteChecklistItemTool;

    @BeforeEach
    void setUp() {
        deleteChecklistItemTool = new DeleteChecklistItemTool(taskChecklistItemManager);
    }

    @Test
    void should_declare_a_destructive_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = deleteChecklistItemTool.definition();

        assertThat(definition.getName()).isEqualTo("delete_checklist_item");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isDestructiveHint()).isTrue();
    }

    @Test
    void should_passivize_checklist_item_and_acknowledge_it() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistItemId":"item-1"}
                """);

        McpToolResult result = deleteChecklistItemTool.call(context, arguments);

        verify(taskChecklistItemManager).passivizeChecklistItem(CHECKLIST_ITEM_ID);
        McpChecklistItemAcknowledgementView view = (McpChecklistItemAcknowledgementView) result.getStructuredContent();
        assertThat(view.getChecklistItemId()).isEqualTo(CHECKLIST_ITEM_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_checklist_item_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> deleteChecklistItemTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("checklistItemId");
                });

        verifyNoInteractions(taskChecklistItemManager);
    }
}
