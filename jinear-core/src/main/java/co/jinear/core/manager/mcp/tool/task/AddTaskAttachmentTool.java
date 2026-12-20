package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.converter.mcp.McpFileContentTypeConverter;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpAddTaskAttachmentInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskAttachmentAcknowledgementView;
import co.jinear.core.system.util.ByteArrayMultipartFile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class AddTaskAttachmentTool implements McpTool {

    private static final String MULTIPART_FIELD = "file";
    private static final String TEXT_CONTENT_TYPE = "text/plain";

    private final TaskMediaManager taskMediaManager;
    private final McpLinkConverter mcpLinkConverter;
    private final McpFileContentTypeConverter mcpFileContentTypeConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("add_task_attachment")
                .title("Attach a file to a task")
                .description("Attaches a new text file, such as Markdown, CSV or JSON, to a task, attributed to the "
                             + "signed in account. The content travels in the call as text. For a binary file such as an "
                             + "image, a PDF or a video, use start_task_attachment_upload, which uploads the file straight "
                             + "to storage. Needs a PRO workspace with free storage. Returns the new attachment's id and a "
                             + "downloadUrl for the person.")
                .input(McpSchemaGenerator.forInput(McpAddTaskAttachmentInput.class))
                .output(McpSchemaGenerator.forType(McpTaskAttachmentAcknowledgementView.class))
                .write()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpAddTaskAttachmentInput input = args.bind(McpAddTaskAttachmentInput.class);
        byte[] content = input.getText().getBytes(StandardCharsets.UTF_8);
        if (content.length == 0) {
            return McpToolResult.error("mcp.error.attachment.empty");
        }
        String contentType = mcpFileContentTypeConverter.declaredOrGuessedContentType(input.getContentType(), input.getFileName(), TEXT_CONTENT_TYPE);
        MultipartFile file = new ByteArrayMultipartFile(MULTIPART_FIELD, input.getFileName(), contentType, content);
        String mediaId = taskMediaManager.uploadTaskMedia(input.getTaskId(), file).getMediaId();
        String downloadUrl = mcpLinkConverter.taskAttachmentDownloadUrl(input.getTaskId(), mediaId);
        return McpToolResult.of(McpTaskAttachmentAcknowledgementView.of(input.getTaskId(), mediaId, input.getFileName(), (long) content.length, downloadUrl));
    }
}
