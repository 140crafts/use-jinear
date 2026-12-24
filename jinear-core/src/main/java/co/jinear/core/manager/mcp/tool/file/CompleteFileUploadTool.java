package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpCompleteFileUploadInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileAcknowledgementView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompleteFileUploadTool implements McpTool {

    private final MaterialOperationManager materialOperationManager;
    private final McpViewConverter mcpViewConverter;
    private final McpLinkConverter mcpLinkConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("complete_file_upload")
                .title("Complete a file upload to the workspace files")
                .description("Completes an upload started with start_file_upload. Checks that the file is in storage "
                             + "and makes it ready in the workspace files. Only the account that started the upload can "
                             + "complete it. Fails while the file is not uploaded. Returns the file's id, name, type, "
                             + "size and a Jinear download link for the person.")
                .input(McpSchemaGenerator.forInput(McpCompleteFileUploadInput.class))
                .output(McpSchemaGenerator.forType(McpFileAcknowledgementView.class))
                .write()
                .scopes(OauthScope.FILES_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpCompleteFileUploadInput input = args.bind(McpCompleteFileUploadInput.class);
        context.setWorkspaceId(input.getWorkspaceId());
        MaterialDto material = materialOperationManager.completeFileUpload(input.getWorkspaceId(), input.getMaterialId());
        String url = mcpLinkConverter.fileDownloadUrl(material.getMaterialId());
        return McpToolResult.of(mcpViewConverter.fileAcknowledgement(material, url));
    }
}
