package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskDuplicateManager;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskDetailEnvelopeView;
import co.jinear.core.model.mcp.view.McpTaskDetailView;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DuplicateTaskToolTest extends BaseTest {

    @Mock
    private TaskDuplicateManager taskDuplicateManager;

    private DuplicateTaskTool duplicateTaskTool;

    @BeforeEach
    void setUp() {
        duplicateTaskTool = new DuplicateTaskTool(taskDuplicateManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_makes_a_new_task_on_every_call() {
        McpToolDefinition definition = duplicateTaskTool.definition();

        assertThat(definition.getName()).isEqualTo("duplicate_task");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isFalse();
    }

    @Test
    void should_duplicate_task_and_return_the_copy_with_its_source() {
        RelatedTaskDto sourceTask = new RelatedTaskDto();
        sourceTask.setTaskId("task-source");
        TaskDto duplicatedTask = new TaskDto();
        duplicatedTask.setTaskId("task-copy");
        duplicatedTask.setWorkspaceId("w");
        duplicatedTask.setDuplicatedFromTask(sourceTask);
        TaskResponse response = new TaskResponse();
        response.setTaskDto(duplicatedTask);
        when(taskDuplicateManager.duplicateTask("task-source")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-source"}
                """);

        McpToolResult result = duplicateTaskTool.call(context, arguments);

        McpTaskDetailView view = ((McpTaskDetailEnvelopeView) result.getStructuredContent()).getTask();
        assertThat(view.getTaskId()).isEqualTo("task-copy");
        assertThat(view.getDuplicatedFromTaskId()).isEqualTo("task-source");
        assertThat(context.getWorkspaceId()).isEqualTo("w");
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> duplicateTaskTool.call(context, arguments)).isInstanceOf(McpToolException.class);

        verifyNoInteractions(taskDuplicateManager);
    }
}
