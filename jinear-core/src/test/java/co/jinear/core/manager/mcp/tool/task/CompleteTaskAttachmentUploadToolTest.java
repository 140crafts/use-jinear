package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.manager.mcp.tool.McpRealCatalog;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskAttachmentAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CompleteTaskAttachmentUploadToolTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String MEDIA_ID = "media-1";
    private static final String DOWNLOAD_URL = "https://api.jinear.co/v1/task/media/task-1/download/media-1";

    @Mock
    private TaskMediaManager taskMediaManager;

    private CompleteTaskAttachmentUploadTool completeTaskAttachmentUploadTool;

    @BeforeEach
    void setUp() {
        McpLinkConverter mcpLinkConverter = new McpLinkConverter(McpRealCatalog.oauthProperties());
        completeTaskAttachmentUploadTool = new CompleteTaskAttachmentUploadTool(taskMediaManager, mcpLinkConverter);
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = completeTaskAttachmentUploadTool.definition();

        assertThat(definition.getName()).isEqualTo("complete_task_attachment_upload");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_complete_the_upload_and_return_the_attachment_with_its_download_url() {
        MediaDto completedMedia = new MediaDto();
        completedMedia.setMediaId(MEDIA_ID);
        completedMedia.setOriginalName("report.pdf");
        completedMedia.setSize(2048L);
        when(taskMediaManager.completeTaskMediaUpload(TASK_ID, MEDIA_ID)).thenReturn(completedMedia);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","mediaId":"media-1"}
                """);

        McpToolResult result = completeTaskAttachmentUploadTool.call(context, arguments);

        McpTaskAttachmentAcknowledgementView view = (McpTaskAttachmentAcknowledgementView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(view.getTaskId()).isEqualTo(TASK_ID);
        assertThat(view.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(view.getName()).isEqualTo("report.pdf");
        assertThat(view.getSize()).isEqualTo(2048L);
        assertThat(view.getDownloadUrl()).isEqualTo(DOWNLOAD_URL);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_media_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        assertThatThrownBy(() -> completeTaskAttachmentUploadTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("mediaId");
                });

        verifyNoInteractions(taskMediaManager);
    }
}
