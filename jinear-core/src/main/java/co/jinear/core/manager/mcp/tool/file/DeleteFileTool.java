package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpFileOrFolderInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileDeleteAcknowledgementView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeleteFileTool implements McpTool {

    private final MaterialOperationManager materialOperationManager;
    private final MaterialManager materialManager;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("delete_file")
                .title("Delete a file or folder")
                .description("Deletes a file, or a folder with all the files and folders inside it, from a workspace's "
                             + "file storage. The stored file contents are removed too, so this cannot be undone. Only "
                             + "the owner of the item, or a workspace owner or admin, can delete it.")
                .input(McpSchemaGenerator.forInput(McpFileOrFolderInput.class))
                .output(McpSchemaGenerator.acknowledgement("materialId", "The file or folder that was deleted."))
                .destructive()
                .scopes(OauthScope.FILES_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpFileOrFolderInput input = args.bind(McpFileOrFolderInput.class);
        MaterialDto material = materialManager.retrieve(input.getMaterialId()).getMaterialDto();
        context.setWorkspaceId(material.getWorkspaceId());
        materialOperationManager.deletePermanent(input.getMaterialId());
        return McpToolResult.of(McpFileDeleteAcknowledgementView.of(input.getMaterialId()));
    }
}
