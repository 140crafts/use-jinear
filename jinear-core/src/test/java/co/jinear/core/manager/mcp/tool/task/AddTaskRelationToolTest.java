package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskRelationManager;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskRelationEnvelopeView;
import co.jinear.core.model.mcp.view.McpTaskRelationView;
import co.jinear.core.model.request.task.TaskRelationInitializeRequest;
import co.jinear.core.model.response.task.TaskRelationResponse;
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

class AddTaskRelationToolTest extends BaseTest {

    @Mock
    private TaskRelationManager taskRelationManager;

    private AddTaskRelationTool addTaskRelationTool;

    @BeforeEach
    void setUp() {
        addTaskRelationTool = new AddTaskRelationTool(taskRelationManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = addTaskRelationTool.definition();

        assertThat(definition.getName()).isEqualTo("add_task_relation");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_return_the_relation_id() {
        RelatedTaskDto relatedTask = new RelatedTaskDto();
        relatedTask.setTitle("Parent");
        TaskRelationDto relation = new TaskRelationDto();
        relation.setTaskRelationId("rel-9");
        relation.setTaskId("task-1");
        relation.setRelatedTaskId("task-2");
        relation.setRelationType(TaskRelationType.SUBTASK);
        relation.setRelatedTask(relatedTask);
        TaskRelationResponse response = new TaskRelationResponse();
        response.setTaskRelationDto(relation);
        when(taskRelationManager.initializeTaskRelation(any(TaskRelationInitializeRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","relatedTaskId":"task-2","relationType":"SUBTASK"}
                """);

        McpToolResult result = addTaskRelationTool.call(context, arguments);

        ArgumentCaptor<TaskRelationInitializeRequest> requestCaptor = ArgumentCaptor.forClass(TaskRelationInitializeRequest.class);
        verify(taskRelationManager).initializeTaskRelation(requestCaptor.capture());
        TaskRelationInitializeRequest request = requestCaptor.getValue();
        assertThat(request.getTaskId()).isEqualTo("task-1");
        assertThat(request.getRelatedTaskId()).isEqualTo("task-2");
        assertThat(request.getRelation()).isEqualTo(TaskRelationType.SUBTASK);
        McpTaskRelationView view = ((McpTaskRelationEnvelopeView) result.getStructuredContent()).getRelation();
        assertThat(view.getTaskRelationId()).isEqualTo("rel-9");
        assertThat(view.getRelationType()).isEqualTo("SUBTASK");
        assertThat(view.getRelatedTaskTitle()).isEqualTo("Parent");
    }

    @Test
    void should_throw_mcp_tool_exception_when_relation_type_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","relatedTaskId":"task-2"}
                """);

        assertThatThrownBy(() -> addTaskRelationTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("relationType");
                });

        verifyNoInteractions(taskRelationManager);
    }
}
