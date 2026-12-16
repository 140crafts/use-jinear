package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskCommentManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpCommentView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.response.task.PaginatedTaskCommentResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListTaskCommentsToolTest extends BaseTest {

    private static final String TASK_ID = "task-1";

    @Mock
    private TaskCommentManager taskCommentManager;

    private ListTaskCommentsTool listTaskCommentsTool;

    @BeforeEach
    void setUp() {
        listTaskCommentsTool = new ListTaskCommentsTool(taskCommentManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = listTaskCommentsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_task_comments");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_comments_of_the_task_for_the_page() {
        PlainAccountProfileDto owner = new PlainAccountProfileDto();
        owner.setUsername("cagdas");
        RichTextDto richText = new RichTextDto();
        richText.setValue("<p>Looks good</p>");
        CommentDto quote = new CommentDto();
        quote.setCommentId("comment-1");
        CommentDto comment = new CommentDto();
        comment.setCommentId("comment-2");
        comment.setTaskId(TASK_ID);
        comment.setOwnerId("account-1");
        comment.setOwner(owner);
        comment.setRichText(richText);
        comment.setQuote(quote);
        comment.setCreatedDate(Date.from(Instant.parse("2026-12-01T10:00:00Z")));
        PaginatedTaskCommentResponse response = new PaginatedTaskCommentResponse();
        response.setCommentsPage(new PageDto<>(new PageImpl<>(List.of(comment))));
        when(taskCommentManager.retrieveTaskComments(TASK_ID, 1)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","page":1}
                """);

        McpToolResult result = listTaskCommentsTool.call(context, arguments);

        McpCommentView view = ((McpPageView<McpCommentView>) result.getStructuredContent()).getItems().getFirst();
        assertThat(view.getCommentId()).isEqualTo("comment-2");
        assertThat(view.getTaskId()).isEqualTo(TASK_ID);
        assertThat(view.getAuthorAccountId()).isEqualTo("account-1");
        assertThat(view.getAuthorUsername()).isEqualTo("cagdas");
        assertThat(view.getBody()).isEqualTo("<p>Looks good</p>");
        assertThat(view.getQuoteCommentId()).isEqualTo("comment-1");
        assertThat(view.getCreatedAt()).isEqualTo("2026-12-01T10:00:00Z");
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listTaskCommentsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskId");
                });

        verifyNoInteractions(taskCommentManager);
    }
}
