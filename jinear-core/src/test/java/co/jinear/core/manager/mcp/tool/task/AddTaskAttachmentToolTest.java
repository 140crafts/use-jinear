package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpFileContentTypeConverter;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.manager.mcp.tool.McpRealCatalog;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskAttachmentAcknowledgementView;
import co.jinear.core.model.response.task.TaskMediaUploadResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AddTaskAttachmentToolTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String MEDIA_ID = "media-1";
    private static final String DOWNLOAD_URL = "https://api.jinear.co/v1/task/media/task-1/download/media-1";

    @Mock
    private TaskMediaManager taskMediaManager;

    private AddTaskAttachmentTool addTaskAttachmentTool;

    @BeforeEach
    void setUp() {
        McpLinkConverter mcpLinkConverter = new McpLinkConverter(McpRealCatalog.oauthProperties());
        addTaskAttachmentTool = new AddTaskAttachmentTool(taskMediaManager, mcpLinkConverter, new McpFileContentTypeConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = addTaskAttachmentTool.definition();

        assertThat(definition.getName()).isEqualTo("add_task_attachment");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_store_text_as_utf8_with_a_content_type_guessed_from_the_name() throws IOException {
        uploadSucceeds();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"notes.txt","text":"Grüße"}
                """);

        McpToolResult result = addTaskAttachmentTool.call(context, arguments);

        byte[] expected = "Grüße".getBytes(StandardCharsets.UTF_8);
        MultipartFile file = uploaded();
        assertThat(file.getBytes()).isEqualTo(expected);
        assertThat(file.getOriginalFilename()).isEqualTo("notes.txt");
        assertThat(file.getContentType()).isEqualTo("text/plain");
        McpTaskAttachmentAcknowledgementView view = (McpTaskAttachmentAcknowledgementView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(view.getTaskId()).isEqualTo(TASK_ID);
        assertThat(view.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(view.getName()).isEqualTo("notes.txt");
        assertThat(view.getSize()).isEqualTo(expected.length);
        assertThat(view.getDownloadUrl()).isEqualTo(DOWNLOAD_URL);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_decode_base64_even_when_it_is_wrapped() throws IOException {
        uploadSucceeds();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"chart.png","contentBase64":"iVBO\\nRw=="}
                """);

        McpToolResult result = addTaskAttachmentTool.call(context, arguments);

        MultipartFile file = uploaded();
        assertThat(result.isError()).isFalse();
        assertThat(file.getBytes()).isEqualTo(new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        assertThat(file.getContentType()).isEqualTo("image/png");
    }

    @Test
    void should_use_the_explicit_content_type_when_given() {
        uploadSucceeds();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"notes.txt","contentType":"text/markdown","text":"# Title"}
                """);

        addTaskAttachmentTool.call(context, arguments);

        assertThat(uploaded().getContentType()).isEqualTo("text/markdown");
    }

    @Test
    void should_fall_back_to_a_generic_binary_type_for_an_unknown_extension() {
        uploadSucceeds();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"blob.jinearunknown","contentBase64":"AAEC"}
                """);

        addTaskAttachmentTool.call(context, arguments);

        assertThat(uploaded().getContentType()).isEqualTo("application/octet-stream");
    }

    @Test
    void should_fall_back_to_plain_text_for_text_with_an_unknown_extension() {
        uploadSucceeds();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"notes.jinearunknown","text":"hello"}
                """);

        addTaskAttachmentTool.call(context, arguments);

        assertThat(uploaded().getContentType()).isEqualTo("text/plain");
    }

    @Test
    void should_return_error_when_both_content_fields_are_given() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"a.txt","text":"a","contentBase64":"YQ=="}
                """);

        McpToolResult result = addTaskAttachmentTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.attachment.one-content");
        verifyNoInteractions(taskMediaManager);
    }

    @Test
    void should_return_error_when_no_content_is_given() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"a.txt"}
                """);

        McpToolResult result = addTaskAttachmentTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.attachment.one-content");
        verifyNoInteractions(taskMediaManager);
    }

    @Test
    void should_return_error_when_base64_is_invalid() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"a.png","contentBase64":"not base64!"}
                """);

        McpToolResult result = addTaskAttachmentTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.attachment.invalid-base64");
        verifyNoInteractions(taskMediaManager);
    }

    @Test
    void should_return_error_when_content_is_empty() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","fileName":"a.txt","text":""}
                """);

        McpToolResult result = addTaskAttachmentTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.attachment.empty");
        verifyNoInteractions(taskMediaManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_file_name_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","text":"a"}
                """);

        assertThatThrownBy(() -> addTaskAttachmentTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("fileName");
                });

        verifyNoInteractions(taskMediaManager);
    }

    private void uploadSucceeds() {
        TaskMediaUploadResponse response = new TaskMediaUploadResponse(MEDIA_ID);
        when(taskMediaManager.uploadTaskMedia(eq(TASK_ID), any(MultipartFile.class))).thenReturn(response);
    }

    private MultipartFile uploaded() {
        ArgumentCaptor<MultipartFile> fileCaptor = ArgumentCaptor.forClass(MultipartFile.class);
        verify(taskMediaManager).uploadTaskMedia(eq(TASK_ID), fileCaptor.capture());
        return fileCaptor.getValue();
    }
}
