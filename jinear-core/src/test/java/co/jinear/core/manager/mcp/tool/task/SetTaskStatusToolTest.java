package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskUpdateManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskEnvelopeView;
import co.jinear.core.model.mcp.view.McpTaskView;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SetTaskStatusToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private TaskUpdateManager taskUpdateManager;

    private SetTaskStatusTool setTaskStatusTool;

    @BeforeEach
    void setUp() {
        setTaskStatusTool = new SetTaskStatusTool(taskUpdateManager, new McpViewConverter());
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = setTaskStatusTool.definition();

        assertThat(definition.getName()).isEqualTo("set_task_status");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_change_the_workflow_status_and_return_the_task() {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId(WORKSPACE_ID);
        task.setWorkflowStatusId("status-2");
        TaskResponse response = new TaskResponse();
        response.setTaskDto(task);
        when(taskUpdateManager.updateTaskWorkflowStatus("task-1", "status-2")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","workflowStatusId":"status-2"}
                """);

        McpToolResult result = setTaskStatusTool.call(context, arguments);

        McpTaskView view = ((McpTaskEnvelopeView) result.getStructuredContent()).getTask();
        assertThat(view.getTaskId()).isEqualTo("task-1");
        assertThat(view.getWorkflowStatusId()).isEqualTo("status-2");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_workflow_status_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        assertThatThrownBy(() -> setTaskStatusTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workflowStatusId");
                });

        verifyNoInteractions(taskUpdateManager);
    }
}
