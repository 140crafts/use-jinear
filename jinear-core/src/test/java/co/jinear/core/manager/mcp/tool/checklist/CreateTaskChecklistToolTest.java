package co.jinear.core.manager.mcp.tool.checklist;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskChecklistManager;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpChecklistEnvelopeView;
import co.jinear.core.model.mcp.view.McpChecklistItemView;
import co.jinear.core.model.mcp.view.McpChecklistView;
import co.jinear.core.model.request.task.InitializeChecklistRequest;
import co.jinear.core.model.response.task.RetrieveChecklistResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateTaskChecklistToolTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String CHECKLIST_ID = "checklist-1";

    @Mock
    private TaskChecklistManager taskChecklistManager;

    private CreateTaskChecklistTool createTaskChecklistTool;

    @BeforeEach
    void setUp() {
        createTaskChecklistTool = new CreateTaskChecklistTool(taskChecklistManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = createTaskChecklistTool.definition();

        assertThat(definition.getName()).isEqualTo("create_task_checklist");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_create_checklist_with_its_first_item_and_return_it() {
        ChecklistItemDto firstItem = new ChecklistItemDto();
        firstItem.setChecklistItemId("item-1");
        firstItem.setChecklistId(CHECKLIST_ID);
        firstItem.setLabel("first");
        firstItem.setIsChecked(Boolean.FALSE);
        firstItem.setCreatedDate(new Date(1000L));
        ChecklistDto checklistDto = new ChecklistDto();
        checklistDto.setChecklistId(CHECKLIST_ID);
        checklistDto.setTaskId(TASK_ID);
        checklistDto.setTitle("Release");
        checklistDto.setChecklistItems(Set.of(firstItem));
        RetrieveChecklistResponse response = new RetrieveChecklistResponse();
        response.setChecklistDto(checklistDto);
        when(taskChecklistManager.initializeChecklist(any(InitializeChecklistRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","title":"Release","firstItemLabel":"first"}
                """);

        McpToolResult result = createTaskChecklistTool.call(context, arguments);

        ArgumentCaptor<InitializeChecklistRequest> requestCaptor = ArgumentCaptor.forClass(InitializeChecklistRequest.class);
        verify(taskChecklistManager).initializeChecklist(requestCaptor.capture());
        InitializeChecklistRequest request = requestCaptor.getValue();
        assertThat(request.getTaskId()).isEqualTo(TASK_ID);
        assertThat(request.getTitle()).isEqualTo("Release");
        assertThat(request.getInitialItemLabel()).isEqualTo("first");
        McpChecklistView checklist = ((McpChecklistEnvelopeView) result.getStructuredContent()).getChecklist();
        assertThat(checklist.getChecklistId()).isEqualTo(CHECKLIST_ID);
        assertThat(checklist.getTaskId()).isEqualTo(TASK_ID);
        assertThat(checklist.getTitle()).isEqualTo("Release");
        assertThat(checklist.getItems()).extracting(McpChecklistItemView::getLabel).containsExactly("first");
    }

    @Test
    void should_throw_mcp_tool_exception_when_title_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        assertThatThrownBy(() -> createTaskChecklistTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("title");
                });

        verifyNoInteractions(taskChecklistManager);
    }
}
