package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.converter.mcp.McpViewConverter;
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
import co.jinear.core.model.mcp.input.McpRenameFileInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileView;
import co.jinear.core.model.request.material.MaterialRenameRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RenameFileTool implements McpTool {

    private final MaterialOperationManager materialOperationManager;
    private final MaterialManager materialManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("rename_file")
                .title("Rename a file or folder")
                .description("Renames a file or a folder in a workspace's file storage. Only the owner of the item, "
                             + "or a workspace owner or admin, can rename it. Returns the item with its new name.")
                .input(McpSchemaGenerator.forInput(McpRenameFileInput.class))
                .output(McpSchemaGenerator.forType(McpFileView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.FILES_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpRenameFileInput input = args.bind(McpRenameFileInput.class);
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(input.getMaterialId());
        request.setNewName(input.getName());
        materialOperationManager.rename(request);
        MaterialDto renamedMaterial = materialManager.retrieve(input.getMaterialId()).getMaterialDto();
        context.setWorkspaceId(renamedMaterial.getWorkspaceId());
        return McpToolResult.of(mcpViewConverter.file(renamedMaterial));
    }
}
