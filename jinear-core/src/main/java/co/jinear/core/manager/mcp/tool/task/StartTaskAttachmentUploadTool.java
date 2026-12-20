package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.converter.mcp.McpFileContentTypeConverter;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpStartTaskAttachmentUploadInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpHttpHeaderView;
import co.jinear.core.model.mcp.view.McpTaskAttachmentUploadView;
import co.jinear.core.model.request.media.MediaUploadUrlRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StartTaskAttachmentUploadTool implements McpTool {

    private static final String BINARY_CONTENT_TYPE = "application/octet-stream";

    private final TaskMediaManager taskMediaManager;
    private final McpFileContentTypeConverter mcpFileContentTypeConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("start_task_attachment_upload")
                .title("Start a file upload to a task")
                .description("Starts a direct upload of a file of any size or type, such as an image, a PDF or a video, "
                             + "to a task. Returns a presigned uploadUrl, the HTTP method and the headers that the upload "
                             + "request needs, and a mediaId. The file bytes go straight to storage, not through this "
                             + "connection. The file becomes a task attachment when complete_task_attachment_upload is "
                             + "called with the mediaId after the upload. Needs a PRO workspace with free storage for size.")
                .input(McpSchemaGenerator.forInput(McpStartTaskAttachmentUploadInput.class))
                .output(McpSchemaGenerator.forType(McpTaskAttachmentUploadView.class))
                .write()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpStartTaskAttachmentUploadInput input = args.bind(McpStartTaskAttachmentUploadInput.class);
        String contentType = mcpFileContentTypeConverter.declaredOrGuessedContentType(input.getContentType(), input.getFileName(), BINARY_CONTENT_TYPE);
        MediaUploadUrlRequest request = new MediaUploadUrlRequest();
        request.setOriginalName(input.getFileName());
        request.setContentType(contentType);
        request.setFileSize(input.getSize());
        WaitingMediaResultDto waitingMedia = taskMediaManager.retrieveTaskMediaUploadUrl(input.getTaskId(), request).getWaitingMediaResultDto();
        List<McpHttpHeaderView> uploadHeaders = List.of(
                McpHttpHeaderView.of(HttpHeaders.CONTENT_TYPE, contentType),
                McpHttpHeaderView.of(HttpHeaders.CONTENT_LENGTH, String.valueOf(input.getSize())));
        String expiresAt = DateTimeFormatter.ISO_INSTANT.format(waitingMedia.getUploadWindowExpiresAt().toInstant());
        return McpToolResult.of(McpTaskAttachmentUploadView.of(input.getTaskId(), waitingMedia.getMediaId(),
                waitingMedia.getPresignedUrl(), HttpMethod.PUT.name(), uploadHeaders, expiresAt));
    }
}
