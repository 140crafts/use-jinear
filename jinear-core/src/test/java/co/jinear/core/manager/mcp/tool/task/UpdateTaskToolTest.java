package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskCustomFieldValueManager;
import co.jinear.core.manager.task.TaskUpdateManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import co.jinear.core.model.mcp.view.McpTaskAcknowledgementView;
import co.jinear.core.model.request.task.TaskAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskCollaboratorUpdateRequest;
import co.jinear.core.model.request.task.TaskDateUpdateRequest;
import co.jinear.core.model.request.task.TaskUpdateDescriptionRequest;
import co.jinear.core.model.request.task.TaskUpdateTitleRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class UpdateTaskToolTest extends BaseTest {

    private static final String TASK_ID = "task-1";

    @Mock
    private TaskUpdateManager taskUpdateManager;

    @Mock
    private TaskCustomFieldValueManager taskCustomFieldValueManager;

    private UpdateTaskTool updateTaskTool;

    @BeforeEach
    void setUp() {
        updateTaskTool = new UpdateTaskTool(taskUpdateManager, taskCustomFieldValueManager);
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = updateTaskTool.definition();

        assertThat(definition.getName()).isEqualTo("update_task");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_be_constructible_with_its_own_dependencies_alone() {
        String name = updateTaskTool.name();

        assertThat(name).isEqualTo("update_task");
    }

    @Test
    void should_update_title_description_and_assignee() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","title":"Ship it","description":"<p>Body</p>","assignedTo":"account-2"}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        ArgumentCaptor<TaskUpdateTitleRequest> titleCaptor = ArgumentCaptor.forClass(TaskUpdateTitleRequest.class);
        verify(taskUpdateManager).updateTaskTitle(eq(TASK_ID), titleCaptor.capture());
        assertThat(titleCaptor.getValue().getTitle()).isEqualTo("Ship it");
        ArgumentCaptor<TaskUpdateDescriptionRequest> descriptionCaptor = ArgumentCaptor.forClass(TaskUpdateDescriptionRequest.class);
        verify(taskUpdateManager).updateTaskDescription(eq(TASK_ID), descriptionCaptor.capture());
        assertThat(descriptionCaptor.getValue().getDescription()).isEqualTo("<p>Body</p>");
        ArgumentCaptor<TaskAssigneeUpdateRequest> assigneeCaptor = ArgumentCaptor.forClass(TaskAssigneeUpdateRequest.class);
        verify(taskUpdateManager).updateTaskAssignee(eq(TASK_ID), assigneeCaptor.capture());
        assertThat(assigneeCaptor.getValue().getAssigneeId()).isEqualTo("account-2");
        verifyNoMoreInteractions(taskUpdateManager);
        McpTaskAcknowledgementView view = (McpTaskAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskId()).isEqualTo(TASK_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_unassign_the_task_with_an_empty_assignee() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","assignedTo":""}
                """);

        updateTaskTool.call(context, arguments);

        ArgumentCaptor<TaskAssigneeUpdateRequest> assigneeCaptor = ArgumentCaptor.forClass(TaskAssigneeUpdateRequest.class);
        verify(taskUpdateManager).updateTaskAssignee(eq(TASK_ID), assigneeCaptor.capture());
        assertThat(assigneeCaptor.getValue().getAssigneeId()).isNull();
    }

    @Test
    void should_set_the_topic_and_replace_the_collaborators() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","topicId":"topic-1","collaboratorIds":["a","b"]}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isFalse();
        verify(taskUpdateManager).updateTaskTopic(TASK_ID, "topic-1");
        ArgumentCaptor<TaskCollaboratorUpdateRequest> collaboratorCaptor = ArgumentCaptor.forClass(TaskCollaboratorUpdateRequest.class);
        verify(taskUpdateManager).updateTaskCollaborators(eq(TASK_ID), collaboratorCaptor.capture());
        assertThat(collaboratorCaptor.getValue().getCollaboratorIds()).containsExactly("a", "b");
    }

    @Test
    void should_remove_the_topic_on_an_empty_string_and_clear_collaborators_on_an_empty_list() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","topicId":"","collaboratorIds":[]}
                """);

        updateTaskTool.call(context, arguments);

        verify(taskUpdateManager).removeTaskTopic(TASK_ID);
        verify(taskUpdateManager, never()).updateTaskTopic(any(), any());
        ArgumentCaptor<TaskCollaboratorUpdateRequest> collaboratorCaptor = ArgumentCaptor.forClass(TaskCollaboratorUpdateRequest.class);
        verify(taskUpdateManager).updateTaskCollaborators(eq(TASK_ID), collaboratorCaptor.capture());
        assertThat(collaboratorCaptor.getValue().getCollaboratorIds()).isEmpty();
    }

    @Test
    void should_return_error_instead_of_clearing_the_other_date_when_only_one_date_is_given() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","dueDate":"2026-09-01"}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.task.dates-pair");
        verifyNoInteractions(taskUpdateManager);
    }

    @Test
    void should_accept_both_dates_together() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","startDate":"2026-09-01","dueDate":"2026-09-05"}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isFalse();
        ArgumentCaptor<TaskDateUpdateRequest> datesCaptor = ArgumentCaptor.forClass(TaskDateUpdateRequest.class);
        verify(taskUpdateManager).updateTaskDates(eq(TASK_ID), datesCaptor.capture());
        TaskDateUpdateRequest request = datesCaptor.getValue();
        assertThat(request.getAssignedDate().toInstant()).isEqualTo(Instant.parse("2026-09-01T00:00:00Z"));
        assertThat(request.getDueDate().toInstant()).isEqualTo(Instant.parse("2026-09-05T00:00:00Z"));
        assertThat(request.getHasPreciseAssignedDate()).isTrue();
        assertThat(request.getHasPreciseDueDate()).isTrue();
    }

    @Test
    void should_treat_null_dates_as_left_out() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","startDate":null,"dueDate":null}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.task.nothing-to-update");
        verifyNoInteractions(taskUpdateManager);
    }

    @Test
    void should_not_call_title_required_on_an_optional_field() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","title":""}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isFalse();
        verify(taskUpdateManager).updateTaskTitle(eq(TASK_ID), any(TaskUpdateTitleRequest.class));
    }

    @Test
    void should_return_error_when_nothing_is_supplied() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.task.nothing-to-update");
        verifyNoInteractions(taskUpdateManager, taskCustomFieldValueManager);
    }

    @Test
    void should_set_each_custom_field_and_clear_an_entry_without_a_value() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","customFieldValues":[
                    {"fieldId":"points","number":5.5},
                    {"fieldId":"deadline","date":"2026-12-01"},
                    {"fieldId":"size"}
                ]}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isFalse();
        ArgumentCaptor<TaskCustomFieldValueRequest> pointsCaptor = ArgumentCaptor.forClass(TaskCustomFieldValueRequest.class);
        verify(taskCustomFieldValueManager).replaceFieldValuesOfTask(eq(TASK_ID), eq("points"), pointsCaptor.capture());
        assertThat(pointsCaptor.getValue().getNumberValue()).isEqualByComparingTo("5.5");
        ArgumentCaptor<TaskCustomFieldValueRequest> deadlineCaptor = ArgumentCaptor.forClass(TaskCustomFieldValueRequest.class);
        verify(taskCustomFieldValueManager).replaceFieldValuesOfTask(eq(TASK_ID), eq("deadline"), deadlineCaptor.capture());
        assertThat(deadlineCaptor.getValue().getDateValue()).isEqualTo(LocalDate.of(2026, 12, 1));
        verify(taskCustomFieldValueManager).clearFieldValuesOfTask(TASK_ID, "size");
        verifyNoInteractions(taskUpdateManager);
    }

    @Test
    void should_clear_a_field_with_an_empty_text_or_an_empty_id_list() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","customFieldValues":[
                    {"fieldId":"note","text":"  "},
                    {"fieldId":"size","optionIds":[]}
                ]}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isFalse();
        verify(taskCustomFieldValueManager).clearFieldValuesOfTask(TASK_ID, "note");
        verify(taskCustomFieldValueManager).clearFieldValuesOfTask(TASK_ID, "size");
        verify(taskCustomFieldValueManager, never()).replaceFieldValuesOfTask(any(), any(), any());
    }

    @Test
    void should_return_error_with_an_empty_custom_field_list() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","customFieldValues":[]}
                """);

        McpToolResult result = updateTaskTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.task.nothing-to-update");
        verifyNoInteractions(taskCustomFieldValueManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_custom_field_entry_has_no_field_id() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","customFieldValues":[{"text":"no field"}]}
                """);

        assertThatThrownBy(() -> updateTaskTool.call(context, arguments))
                .isInstanceOf(McpToolException.class)
                .hasMessage("mcp.error.argument.constraint");

        verifyNoInteractions(taskCustomFieldValueManager);
    }

    @Test
    void should_describe_each_custom_field_entry_in_the_input_schema() {
        McpSchemaNode schema = updateTaskTool.definition().getInputSchema();

        McpSchemaNode entry = schema.getProperties().get("customFieldValues").getItems();
        assertThat(entry.getType()).isEqualTo(McpSchemaNode.TYPE_OBJECT);
        assertThat(entry.getRequired()).containsExactly("fieldId");
        assertThat(entry.getProperties().get("number").getType()).isEqualTo(McpSchemaNode.TYPE_NUMBER);
        assertThat(entry.getProperties().get("date").getFormat()).isEqualTo(McpSchemaNode.FORMAT_DATE);
        assertThat(entry.getProperties().get("optionIds").getItems().getType()).isEqualTo(McpSchemaNode.TYPE_STRING);
    }
}
