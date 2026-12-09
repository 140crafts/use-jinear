package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpRealCatalog;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpTaskAttachmentView;
import co.jinear.core.model.response.task.TaskMediaResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListTaskAttachmentsToolTest extends BaseTest {

    private static final String DOWNLOAD_URL = "https://api.jinear.co/v1/task/media/task-1/download/media-1";

    @Mock
    private TaskMediaManager taskMediaManager;

    private ListTaskAttachmentsTool listTaskAttachmentsTool;

    @BeforeEach
    void setUp() {
        McpLinkConverter mcpLinkConverter = new McpLinkConverter(McpRealCatalog.oauthProperties());
        listTaskAttachmentsTool = new ListTaskAttachmentsTool(taskMediaManager, new McpViewConverter(), mcpLinkConverter);
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = listTaskAttachmentsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_task_attachments");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_give_every_listed_attachment_its_download_url() {
        MediaDto media = new MediaDto();
        media.setMediaId("media-1");
        media.setRelatedObjectId("task-1");
        media.setOriginalName("notes.txt");
        media.setContentType("text/plain");
        media.setSize(12L);
        media.setVisibility(MediaVisibilityType.PRIVATE);
        TaskMediaResponse response = new TaskMediaResponse();
        response.setData(List.of(media));
        when(taskMediaManager.retrieveTaskMediaList("task-1")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        McpToolResult result = listTaskAttachmentsTool.call(context, arguments);

        McpListView<McpTaskAttachmentView> view = (McpListView<McpTaskAttachmentView>) result.getStructuredContent();
        McpTaskAttachmentView item = view.getItems().getFirst();
        assertThat(view.getCount()).isEqualTo(1);
        assertThat(item.getName()).isEqualTo("notes.txt");
        assertThat(item.getSize()).isEqualTo(12L);
        assertThat(item.getVisibility()).isEqualTo("PRIVATE");
        assertThat(item.getDownloadUrl()).isEqualTo(DOWNLOAD_URL);
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listTaskAttachmentsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskId");
                });

        verifyNoInteractions(taskMediaManager);
    }
}
