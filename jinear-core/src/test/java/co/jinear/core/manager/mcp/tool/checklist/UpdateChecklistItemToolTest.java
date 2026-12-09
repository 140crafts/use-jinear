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
import co.jinear.core.model.request.task.ChecklistItemLabelRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class UpdateChecklistItemToolTest extends BaseTest {

    private static final String CHECKLIST_ITEM_ID = "item-1";

    @Mock
    private TaskChecklistItemManager taskChecklistItemManager;

    private UpdateChecklistItemTool updateChecklistItemTool;

    @BeforeEach
    void setUp() {
        updateChecklistItemTool = new UpdateChecklistItemTool(taskChecklistItemManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = updateChecklistItemTool.definition();

        assertThat(definition.getName()).isEqualTo("update_checklist_item");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_change_label_and_checked_state() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistItemId":"item-1","label":"New text","checked":true}
                """);

        McpToolResult result = updateChecklistItemTool.call(context, arguments);

        ArgumentCaptor<ChecklistItemLabelRequest> requestCaptor = ArgumentCaptor.forClass(ChecklistItemLabelRequest.class);
        verify(taskChecklistItemManager).updateLabel(eq(CHECKLIST_ITEM_ID), requestCaptor.capture());
        assertThat(requestCaptor.getValue().getLabel()).isEqualTo("New text");
        verify(taskChecklistItemManager).updateCheckedStatus(CHECKLIST_ITEM_ID, true);
        McpChecklistItemAcknowledgementView view = (McpChecklistItemAcknowledgementView) result.getStructuredContent();
        assertThat(view.getChecklistItemId()).isEqualTo(CHECKLIST_ITEM_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_only_uncheck_item_when_only_checked_is_given() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistItemId":"item-1","checked":false}
                """);

        McpToolResult result = updateChecklistItemTool.call(context, arguments);

        verify(taskChecklistItemManager).updateCheckedStatus(CHECKLIST_ITEM_ID, false);
        verify(taskChecklistItemManager, never()).updateLabel(any(), any());
        assertThat(result.isError()).isFalse();
    }

    @Test
    void should_only_change_label_when_only_label_is_given() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistItemId":"item-1","label":"Only text"}
                """);

        McpToolResult result = updateChecklistItemTool.call(context, arguments);

        verify(taskChecklistItemManager).updateLabel(eq(CHECKLIST_ITEM_ID), any(ChecklistItemLabelRequest.class));
        verify(taskChecklistItemManager, never()).updateCheckedStatus(any(), anyBoolean());
        assertThat(result.isError()).isFalse();
    }

    @Test
    void should_return_error_when_nothing_is_changed() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistItemId":"item-1"}
                """);

        McpToolResult result = updateChecklistItemTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.checklist-item.nothing-to-update");
        verifyNoInteractions(taskChecklistItemManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_checklist_item_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checked":true}
                """);

        assertThatThrownBy(() -> updateChecklistItemTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("checklistItemId");
                });

        verifyNoInteractions(taskChecklistItemManager);
    }
}
