package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskBatchUpdateManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskBatchAcknowledgementView;
import co.jinear.core.model.request.task.TaskBatchAssigneeUpdateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class BatchSetTaskAssigneeToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private TaskBatchUpdateManager taskBatchUpdateManager;
    @Captor
    private ArgumentCaptor<TaskBatchAssigneeUpdateRequest> requestCaptor;

    private BatchSetTaskAssigneeTool batchSetTaskAssigneeTool;

    @BeforeEach
    void setUp() {
        batchSetTaskAssigneeTool = new BatchSetTaskAssigneeTool(taskBatchUpdateManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = batchSetTaskAssigneeTool.definition();

        assertThat(definition.getName()).isEqualTo("batch_set_task_assignee");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isDestructiveHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_pass_all_tasks_in_one_request_and_return_how_many_tasks_there_are() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","taskIds":["task-1","task-2","task-1"],"assignedTo":"account-2"}
                """);

        McpToolResult result = batchSetTaskAssigneeTool.call(context, arguments);

        verify(taskBatchUpdateManager).updateAssigneeOfEachTask(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(requestCaptor.getValue().getTaskIds()).containsExactly("task-1", "task-2", "task-1");
        assertThat(requestCaptor.getValue().getAssigneeId()).isEqualTo("account-2");
        McpTaskBatchAcknowledgementView view = (McpTaskBatchAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskCount()).isEqualTo(2);
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_unassign_with_an_empty_string() {
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","taskIds":["task-1","task-2"],"assignedTo":""}
                """);

        batchSetTaskAssigneeTool.call(McpToolFixtures.context(), arguments);

        verify(taskBatchUpdateManager).updateAssigneeOfEachTask(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getAssigneeId()).isNull();
    }

    @Test
    void should_refuse_a_call_without_the_new_value_instead_of_clearing_it() {
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","taskIds":["task-1","task-2"]}
                """);

        assertThatThrownBy(() -> batchSetTaskAssigneeTool.call(McpToolFixtures.context(), arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("assignedTo");
                });

        verifyNoInteractions(taskBatchUpdateManager);
    }

    @Test
    void should_refuse_an_empty_task_list() {
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","taskIds":[],"assignedTo":"account-2"}
                """);

        assertThatThrownBy(() -> batchSetTaskAssigneeTool.call(McpToolFixtures.context(), arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskIds");
                });

        verifyNoInteractions(taskBatchUpdateManager);
    }

    @Test
    void should_refuse_more_tasks_than_the_limit() {
        String tooManyTaskIds = String.join(",", Collections.nCopies(251, "\"task-1\""));
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","taskIds":[%s],"assignedTo":"account-2"}
                """.formatted(tooManyTaskIds));

        assertThatThrownBy(() -> batchSetTaskAssigneeTool.call(McpToolFixtures.context(), arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> assertThat(exception.getArguments()[0]).isEqualTo("taskIds"));

        verifyNoInteractions(taskBatchUpdateManager);
    }
}
