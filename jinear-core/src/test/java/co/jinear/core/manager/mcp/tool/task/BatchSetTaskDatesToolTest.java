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
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import co.jinear.core.model.mcp.view.McpTaskBatchAcknowledgementView;
import co.jinear.core.model.request.task.TaskBatchDatesUpdateRequest;
import co.jinear.core.model.request.task.TaskIdWithDatesUpdateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.time.Instant;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class BatchSetTaskDatesToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private TaskBatchUpdateManager taskBatchUpdateManager;
    @Captor
    private ArgumentCaptor<TaskBatchDatesUpdateRequest> requestCaptor;

    private BatchSetTaskDatesTool batchSetTaskDatesTool;

    @BeforeEach
    void setUp() {
        batchSetTaskDatesTool = new BatchSetTaskDatesTool(taskBatchUpdateManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = batchSetTaskDatesTool.definition();

        assertThat(definition.getName()).isEqualTo("batch_set_task_dates");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isDestructiveHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_give_each_task_its_own_dates_and_return_how_many_tasks_there_are() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","tasks":[
                    {"taskId":"task-1","startDate":"2026-12-08","dueDate":"2026-12-10T17:00:00Z"},
                    {"taskId":"task-2","startDate":"","dueDate":"2026-12-11"}
                ]}
                """);

        McpToolResult result = batchSetTaskDatesTool.call(context, arguments);

        verify(taskBatchUpdateManager).updateDatesOfEachTask(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        TaskIdWithDatesUpdateRequest datesOfFirstTask = requestCaptor.getValue().getDatesOfTasks().getFirst();
        assertThat(datesOfFirstTask.getTaskId()).isEqualTo("task-1");
        assertThat(datesOfFirstTask.getAssignedDate().toInstant()).isEqualTo(Instant.parse("2026-12-08T00:00:00Z"));
        assertThat(datesOfFirstTask.getDueDate().toInstant()).isEqualTo(Instant.parse("2026-12-10T17:00:00Z"));
        assertThat(datesOfFirstTask.getHasPreciseAssignedDate()).isTrue();
        assertThat(datesOfFirstTask.getHasPreciseDueDate()).isTrue();
        TaskIdWithDatesUpdateRequest datesOfSecondTask = requestCaptor.getValue().getDatesOfTasks().getLast();
        assertThat(datesOfSecondTask.getTaskId()).isEqualTo("task-2");
        assertThat(datesOfSecondTask.getAssignedDate()).isNull();
        assertThat(datesOfSecondTask.getDueDate().toInstant()).isEqualTo(Instant.parse("2026-12-11T00:00:00Z"));
        assertThat(datesOfSecondTask.getHasPreciseAssignedDate()).isFalse();
        assertThat(datesOfSecondTask.getHasPreciseDueDate()).isTrue();
        McpTaskBatchAcknowledgementView view = (McpTaskBatchAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskCount()).isEqualTo(2);
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_change_no_task_when_one_entry_has_one_date_only() {
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","tasks":[
                    {"taskId":"task-1","startDate":"2026-12-08","dueDate":"2026-12-10"},
                    {"taskId":"task-2","dueDate":"2026-12-11"}
                ]}
                """);

        McpToolResult result = batchSetTaskDatesTool.call(McpToolFixtures.context(), arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.task.batch-dates-pair");
        verifyNoInteractions(taskBatchUpdateManager);
    }

    @Test
    void should_describe_each_entry_in_the_input_schema() {
        McpSchemaNode entry = batchSetTaskDatesTool.definition().getInputSchema().getProperties().get("tasks").getItems();

        assertThat(entry.getType()).isEqualTo(McpSchemaNode.TYPE_OBJECT);
        assertThat(entry.getRequired()).containsExactly("taskId");
        assertThat(entry.getProperties().get("startDate").getFormat()).isEqualTo(McpSchemaNode.FORMAT_DATE_TIME);
        assertThat(entry.getProperties().get("dueDate").getFormat()).isEqualTo(McpSchemaNode.FORMAT_DATE_TIME);
    }

    @Test
    void should_refuse_an_entry_without_task_id() {
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","tasks":[{"startDate":"2026-12-08","dueDate":"2026-12-10"}]}
                """);

        assertThatThrownBy(() -> batchSetTaskDatesTool.call(McpToolFixtures.context(), arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("tasks[0].taskId");
                });

        verifyNoInteractions(taskBatchUpdateManager);
    }

    @Test
    void should_refuse_an_empty_task_list() {
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","tasks":[]}
                """);

        assertThatThrownBy(() -> batchSetTaskDatesTool.call(McpToolFixtures.context(), arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("tasks");
                });

        verifyNoInteractions(taskBatchUpdateManager);
    }

    @Test
    void should_refuse_more_tasks_than_the_limit() {
        String tooManyEntries = String.join(",", Collections.nCopies(251, "{\"taskId\":\"task-1\",\"startDate\":\"\",\"dueDate\":\"\"}"));
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","tasks":[%s]}
                """.formatted(tooManyEntries));

        assertThatThrownBy(() -> batchSetTaskDatesTool.call(McpToolFixtures.context(), arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> assertThat(exception.getArguments()[0]).isEqualTo("tasks"));

        verifyNoInteractions(taskBatchUpdateManager);
    }
}
