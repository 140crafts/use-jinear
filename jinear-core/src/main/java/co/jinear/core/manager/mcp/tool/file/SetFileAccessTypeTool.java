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
import co.jinear.core.model.mcp.input.McpSetFileAccessTypeInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SetFileAccessTypeTool implements McpTool {

    private final MaterialOperationManager materialOperationManager;
    private final MaterialManager materialManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("set_file_access_type")
                .title("Change who can reach a file or folder")
                .description("Changes the access type of a file or a folder: owner only, workspace members, anyone "
                             + "with the link, or a list of chosen people (GRAINED). A change to or from GRAINED clears "
                             + "the access list; a GRAINED item then starts with only its owner. Only the owner of "
                             + "the item, or a workspace owner or admin, can change it. Returns the item with its new "
                             + "accessType.")
                .input(McpSchemaGenerator.forInput(McpSetFileAccessTypeInput.class))
                .output(McpSchemaGenerator.forType(McpFileView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.FILES_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpSetFileAccessTypeInput input = args.bind(McpSetFileAccessTypeInput.class);
        materialOperationManager.updateAccessType(input.getMaterialId(), input.getAccessType());
        MaterialDto updatedMaterial = materialManager.retrieve(input.getMaterialId()).getMaterialDto();
        context.setWorkspaceId(updatedMaterial.getWorkspaceId());
        return McpToolResult.of(mcpViewConverter.file(updatedMaterial));
    }
}
