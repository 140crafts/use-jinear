package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskInitializeManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskEnvelopeView;
import co.jinear.core.model.mcp.view.McpTaskView;
import co.jinear.core.model.request.task.TaskInitializeChecklistRequest;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateTaskToolTest extends BaseTest {

    @Mock
    private TaskInitializeManager taskInitializeManager;

    private CreateTaskTool createTaskTool;

    @BeforeEach
    void setUp() {
        createTaskTool = new CreateTaskTool(taskInitializeManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = createTaskTool.definition();

        assertThat(definition.getName()).isEqualTo("create_task");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isFalse();
    }

    @Test
    void should_create_task_with_every_field_and_return_it() {
        TaskDto created = new TaskDto();
        created.setTaskId("task-9");
        created.setWorkspaceId("w");
        created.setTitle("New");
        TaskResponse response = new TaskResponse();
        response.setTaskDto(created);
        when(taskInitializeManager.initializeTask(any(TaskInitializeRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","projectId":"t","title":"New","description":"<p>Body</p>","assignedTo":"a",
                 "startDate":"2026-12-01T09:00:00Z","dueDate":"2026-12-05","topicId":"topic-1","boardId":"board-1"}
                """);

        McpToolResult result = createTaskTool.call(context, arguments);

        TaskInitializeRequest request = sentRequest();
        assertThat(request.getWorkspaceId()).isEqualTo("w");
        assertThat(request.getProjectId()).isEqualTo("t");
        assertThat(request.getTitle()).isEqualTo("New");
        assertThat(request.getDescription()).isEqualTo("<p>Body</p>");
        assertThat(request.getAssignedTo()).isEqualTo("a");
        assertThat(request.getAssignedDate().toInstant()).isEqualTo(Instant.parse("2026-12-01T09:00:00Z"));
        assertThat(request.getDueDate().toInstant()).isEqualTo(Instant.parse("2026-12-05T00:00:00Z"));
        assertThat(request.getHasPreciseAssignedDate()).isTrue();
        assertThat(request.getHasPreciseDueDate()).isTrue();
        assertThat(request.getTopicId()).isEqualTo("topic-1");
        assertThat(request.getBoardId()).isEqualTo("board-1");
        assertThat(request.getCustomFieldValues()).isEmpty();
        McpTaskView view = ((McpTaskEnvelopeView) result.getStructuredContent()).getTask();
        assertThat(view.getTaskId()).isEqualTo("task-9");
        assertThat(view.getTitle()).isEqualTo("New");
        assertThat(context.getWorkspaceId()).isEqualTo("w");
    }

    @Test
    void should_mark_dates_as_not_precise_when_they_are_left_out() {
        TaskResponse response = new TaskResponse();
        response.setTaskDto(new TaskDto());
        when(taskInitializeManager.initializeTask(any(TaskInitializeRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","projectId":"t","title":"New"}
                """);

        createTaskTool.call(context, arguments);

        TaskInitializeRequest request = sentRequest();
        assertThat(request.getAssignedDate()).isNull();
        assertThat(request.getDueDate()).isNull();
        assertThat(request.getHasPreciseAssignedDate()).isFalse();
        assertThat(request.getHasPreciseDueDate()).isFalse();
    }

    @Test
    void should_pass_the_parent_and_the_collaborators() {
        TaskResponse response = new TaskResponse();
        response.setTaskDto(new TaskDto());
        when(taskInitializeManager.initializeTask(any(TaskInitializeRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","projectId":"t","title":"Child","parentTaskId":"parent-1","collaboratorIds":["a"]}
                """);

        createTaskTool.call(context, arguments);

        TaskInitializeRequest request = sentRequest();
        assertThat(request.getSubTaskOf()).isEqualTo("parent-1");
        assertThat(request.getCollaboratorIds()).containsExactly("a");
    }

    @Test
    void should_pass_the_custom_field_values() {
        TaskResponse response = new TaskResponse();
        response.setTaskDto(new TaskDto());
        when(taskInitializeManager.initializeTask(any(TaskInitializeRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","projectId":"t","title":"New","customFieldValues":[
                    {"fieldId":"size","optionIds":["size-m"]},
                    {"fieldId":"approved","checked":false}
                ]}
                """);

        createTaskTool.call(context, arguments);

        TaskInitializeRequest request = sentRequest();
        assertThat(request.getCustomFieldValues())
                .extracting(TaskInitializeCustomFieldValueRequest::getTaskCustomFieldId,
                        TaskInitializeCustomFieldValueRequest::getOptionIds,
                        TaskInitializeCustomFieldValueRequest::getBooleanValue)
                .containsExactly(tuple("size", List.of("size-m"), null), tuple("approved", null, false));
    }

    @Test
    void should_pass_the_checklists_with_their_items() {
        TaskResponse response = new TaskResponse();
        response.setTaskDto(new TaskDto());
        when(taskInitializeManager.initializeTask(any(TaskInitializeRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","projectId":"t","title":"New","checklists":[
                    {"title":"Before release","itemLabels":["Write docs","Run tests"]},
                    {"title":"After release"}
                ]}
                """);

        createTaskTool.call(context, arguments);

        assertThat(sentRequest().getChecklists())
                .extracting(TaskInitializeChecklistRequest::getTitle, TaskInitializeChecklistRequest::getItemLabels)
                .containsExactly(tuple("Before release", List.of("Write docs", "Run tests")), tuple("After release", null));
    }

    @Test
    void should_throw_mcp_tool_exception_when_a_checklist_item_is_blank() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","projectId":"t","title":"New","checklists":[{"title":"Before release","itemLabels":[" "]}]}
                """);

        assertThatThrownBy(() -> createTaskTool.call(context, arguments)).isInstanceOf(McpToolException.class);

        verifyNoInteractions(taskInitializeManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_project_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","title":"New"}
                """);

        assertThatThrownBy(() -> createTaskTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("projectId");
                });

        verifyNoInteractions(taskInitializeManager);
    }

    private TaskInitializeRequest sentRequest() {
        ArgumentCaptor<TaskInitializeRequest> requestCaptor = ArgumentCaptor.forClass(TaskInitializeRequest.class);
        verify(taskInitializeManager).initializeTask(requestCaptor.capture());
        return requestCaptor.getValue();
    }
}
