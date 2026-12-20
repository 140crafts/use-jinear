package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpFileContentTypeConverter;
import co.jinear.core.converter.mcp.McpPresignedUploadConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpHttpHeaderView;
import co.jinear.core.model.mcp.view.McpTaskAttachmentUploadView;
import co.jinear.core.model.request.media.MediaUploadUrlRequest;
import co.jinear.core.model.response.media.MediaUploadUrlResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StartTaskAttachmentUploadToolTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String MEDIA_ID = "media-1";
    private static final String PRESIGNED_URL = "https://files.jinear.co/private/task-1/report.pdf?X-Amz-Signature=abc";
    private static final ZonedDateTime UPLOAD_WINDOW_EXPIRES_AT = ZonedDateTime.of(2026, 12, 20, 12, 30, 0, 0, ZoneId.of("Europe/Istanbul"));

    @Mock
    private TaskMediaManager taskMediaManager;

    private StartTaskAttachmentUploadTool startTaskAttachmentUploadTool;

    @BeforeEach
    void setUp() {
        startTaskAttachmentUploadTool = new StartTaskAttachmentUploadTool(taskMediaManager, new McpFileContentTypeConverter(), new McpPresignedUploadConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = startTaskAttachmentUploadTool.definition();

        assertThat(definition.getName()).isEqualTo("start_task_attachment_upload");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getInputSchema().getRequired()).containsExactlyInAnyOrder("taskId", "fileName", "size");
    }

    @Test
    void should_return_the_presigned_url_with_the_signed_headers_and_the_expiry_in_utc() {
        uploadUrlIsGiven();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"report.pdf","size":2048}
                """);

        McpToolResult result = startTaskAttachmentUploadTool.call(context, arguments);

        MediaUploadUrlRequest request = requested();
        assertThat(request.getOriginalName()).isEqualTo("report.pdf");
        assertThat(request.getContentType()).isEqualTo("application/pdf");
        assertThat(request.getFileSize()).isEqualTo(2048L);
        McpTaskAttachmentUploadView view = (McpTaskAttachmentUploadView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(view.getTaskId()).isEqualTo(TASK_ID);
        assertThat(view.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(view.getUploadUrl()).isEqualTo(PRESIGNED_URL);
        assertThat(view.getUploadMethod()).isEqualTo("PUT");
        assertThat(view.getUploadHeaders())
                .extracting(McpHttpHeaderView::getName, McpHttpHeaderView::getValue)
                .containsExactly(tuple("Content-Type", "application/pdf"), tuple("Content-Length", "2048"));
        assertThat(view.getExpiresAt()).isEqualTo("2026-12-20T09:30:00Z");
    }

    @Test
    void should_use_the_explicit_content_type_when_given() {
        uploadUrlIsGiven();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"clip.bin","contentType":"video/webm","size":10}
                """);

        McpToolResult result = startTaskAttachmentUploadTool.call(context, arguments);

        McpTaskAttachmentUploadView view = (McpTaskAttachmentUploadView) result.getStructuredContent();
        assertThat(requested().getContentType()).isEqualTo("video/webm");
        assertThat(view.getUploadHeaders().getFirst().getValue()).isEqualTo("video/webm");
    }

    @Test
    void should_fall_back_to_a_generic_binary_type_for_an_unknown_extension() {
        uploadUrlIsGiven();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"blob.jinearunknown","size":3}
                """);

        startTaskAttachmentUploadTool.call(context, arguments);

        assertThat(requested().getContentType()).isEqualTo("application/octet-stream");
    }

    @Test
    void should_throw_mcp_tool_exception_when_size_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"report.pdf"}
                """);

        assertThatThrownBy(() -> startTaskAttachmentUploadTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("size");
                });

        verifyNoInteractions(taskMediaManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_size_is_zero() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"report.pdf","size":0}
                """);

        assertThatThrownBy(() -> startTaskAttachmentUploadTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("size");
                });

        verifyNoInteractions(taskMediaManager);
    }

    private void uploadUrlIsGiven() {
        MediaUploadUrlResponse response = new MediaUploadUrlResponse();
        response.setWaitingMediaResultDto(WaitingMediaResultDto.builder()
                .mediaId(MEDIA_ID)
                .presignedUrl(PRESIGNED_URL)
                .uploadWindowExpiresAt(UPLOAD_WINDOW_EXPIRES_AT)
                .build());
        when(taskMediaManager.retrieveTaskMediaUploadUrl(eq(TASK_ID), any(MediaUploadUrlRequest.class))).thenReturn(response);
    }

    private MediaUploadUrlRequest requested() {
        ArgumentCaptor<MediaUploadUrlRequest> requestCaptor = ArgumentCaptor.forClass(MediaUploadUrlRequest.class);
        verify(taskMediaManager).retrieveTaskMediaUploadUrl(eq(TASK_ID), requestCaptor.capture());
        return requestCaptor.getValue();
    }
}
