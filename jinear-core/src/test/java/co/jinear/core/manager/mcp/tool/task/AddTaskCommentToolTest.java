package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskCommentManager;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpCommentAcknowledgementView;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.response.task.TaskCommentResponse;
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

class AddTaskCommentToolTest extends BaseTest {

    private static final String TASK_ID = "task-1";

    @Mock
    private TaskCommentManager taskCommentManager;

    private AddTaskCommentTool addTaskCommentTool;

    @BeforeEach
    void setUp() {
        addTaskCommentTool = new AddTaskCommentTool(taskCommentManager);
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = addTaskCommentTool.definition();

        assertThat(definition.getName()).isEqualTo("add_task_comment");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isFalse();
    }

    @Test
    void should_add_comment_with_its_quote_and_return_the_comment_id() {
        CommentDto commentDto = new CommentDto();
        commentDto.setCommentId("comment-2");
        TaskCommentResponse response = new TaskCommentResponse();
        response.setCommentDto(commentDto);
        when(taskCommentManager.initializeComment(any(InitializeTaskCommentRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","comment":"<p>Done</p>","quoteCommentId":"comment-1"}
                """);

        McpToolResult result = addTaskCommentTool.call(context, arguments);

        ArgumentCaptor<InitializeTaskCommentRequest> requestCaptor = ArgumentCaptor.forClass(InitializeTaskCommentRequest.class);
        verify(taskCommentManager).initializeComment(requestCaptor.capture());
        InitializeTaskCommentRequest request = requestCaptor.getValue();
        assertThat(request.getTaskId()).isEqualTo(TASK_ID);
        assertThat(request.getComment()).isEqualTo("<p>Done</p>");
        assertThat(request.getQuoteCommentId()).isEqualTo("comment-1");
        McpCommentAcknowledgementView view = (McpCommentAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskId()).isEqualTo(TASK_ID);
        assertThat(view.getCommentId()).isEqualTo("comment-2");
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_comment_is_blank() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","comment":""}
                """);

        assertThatThrownBy(() -> addTaskCommentTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("comment");
                });

        verifyNoInteractions(taskCommentManager);
    }
}
