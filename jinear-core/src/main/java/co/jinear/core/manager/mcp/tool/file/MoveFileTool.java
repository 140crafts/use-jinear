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
import co.jinear.core.model.mcp.input.McpMoveFileInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileView;
import co.jinear.core.model.request.material.MaterialMoveRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MoveFileTool implements McpTool {

    private final MaterialOperationManager materialOperationManager;
    private final MaterialManager materialManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("move_file")
                .title("Move a file or folder")
                .description("Moves a file or a folder, with everything inside it, to another folder of the same "
                             + "workspace or to the root. Only the owner of the item, or a workspace owner or admin, can "
                             + "move it, and the signed in account must be able to see the target folder. Returns the "
                             + "item with its new parentMaterialId.")
                .input(McpSchemaGenerator.forInput(McpMoveFileInput.class))
                .output(McpSchemaGenerator.forType(McpFileView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.FILES_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpMoveFileInput input = args.bind(McpMoveFileInput.class);
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(input.getMaterialId());
        request.setParentMaterialId(input.getParentFolderId());
        materialOperationManager.moveTo(request);
        MaterialDto movedMaterial = materialManager.retrieve(input.getMaterialId()).getMaterialDto();
        context.setWorkspaceId(movedMaterial.getWorkspaceId());
        return McpToolResult.of(mcpViewConverter.file(movedMaterial));
    }
}
