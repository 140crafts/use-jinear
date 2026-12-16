package co.jinear.core.manager.mcp.tool.checklist;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskChecklistItemManager;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpChecklistItemEnvelopeView;
import co.jinear.core.model.mcp.view.McpChecklistItemView;
import co.jinear.core.model.request.task.ChecklistItemLabelRequest;
import co.jinear.core.model.response.task.ChecklistItemResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AddChecklistItemToolTest extends BaseTest {

    private static final String CHECKLIST_ID = "checklist-1";

    @Mock
    private TaskChecklistItemManager taskChecklistItemManager;

    private AddChecklistItemTool addChecklistItemTool;

    @BeforeEach
    void setUp() {
        addChecklistItemTool = new AddChecklistItemTool(taskChecklistItemManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = addChecklistItemTool.definition();

        assertThat(definition.getName()).isEqualTo("add_checklist_item");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_add_item_and_return_it_with_its_id() {
        ChecklistItemDto checklistItemDto = new ChecklistItemDto();
        checklistItemDto.setChecklistItemId("item-1");
        checklistItemDto.setChecklistId(CHECKLIST_ID);
        checklistItemDto.setLabel("Write release notes");
        checklistItemDto.setIsChecked(Boolean.FALSE);
        ChecklistItemResponse response = new ChecklistItemResponse();
        response.setChecklistItemDto(checklistItemDto);
        when(taskChecklistItemManager.initializeChecklistItem(any(ChecklistItemLabelRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistId":"checklist-1","label":"Write release notes"}
                """);

        McpToolResult result = addChecklistItemTool.call(context, arguments);

        ArgumentCaptor<ChecklistItemLabelRequest> requestCaptor = ArgumentCaptor.forClass(ChecklistItemLabelRequest.class);
        verify(taskChecklistItemManager).initializeChecklistItem(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getChecklistId()).isEqualTo(CHECKLIST_ID);
        assertThat(requestCaptor.getValue().getLabel()).isEqualTo("Write release notes");
        McpChecklistItemView item = ((McpChecklistItemEnvelopeView) result.getStructuredContent()).getChecklistItem();
        assertThat(item.getChecklistItemId()).isEqualTo("item-1");
        assertThat(item.getChecklistId()).isEqualTo(CHECKLIST_ID);
        assertThat(item.getLabel()).isEqualTo("Write release notes");
        assertThat(item.getChecked()).isFalse();
    }

    @Test
    void should_throw_mcp_tool_exception_when_label_is_blank() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"checklistId":"checklist-1","label":""}
                """);

        assertThatThrownBy(() -> addChecklistItemTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("label");
                });

        verifyNoInteractions(taskChecklistItemManager);
    }
}
