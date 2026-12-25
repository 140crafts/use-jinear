package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpCompleteTaskAttachmentUploadInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskAttachmentAcknowledgementView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompleteTaskAttachmentUploadTool implements McpTool {

    private final TaskMediaManager taskMediaManager;
    private final McpLinkConverter mcpLinkConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("complete_task_attachment_upload")
                .title("Complete a file upload to a task")
                .description("Completes an upload started with start_task_attachment_upload. Checks that the file is in "
                             + "storage, attaches it to the task, attributed to the signed in account, and records the "
                             + "attachment in the task activity. Fails while the file is not uploaded. Returns the "
                             + "attachment's id, name, size and a downloadUrl for the person.")
                .input(McpSchemaGenerator.forInput(McpCompleteTaskAttachmentUploadInput.class))
                .output(McpSchemaGenerator.forType(McpTaskAttachmentAcknowledgementView.class))
                .write()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpCompleteTaskAttachmentUploadInput input = args.bind(McpCompleteTaskAttachmentUploadInput.class);
        MediaDto media = taskMediaManager.completeTaskMediaUpload(input.getTaskId(), input.getMediaId());
        String downloadUrl = mcpLinkConverter.taskAttachmentDownloadUrl(input.getTaskId(), media.getMediaId());
        return McpToolResult.of(McpTaskAttachmentAcknowledgementView.of(input.getTaskId(), media.getMediaId(),
                media.getOriginalName(), media.getSize(), downloadUrl));
    }
}
