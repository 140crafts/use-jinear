package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.manager.material.MaterialAccessManager;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpFileAccessInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileAccessAcknowledgementView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AddFileAccessTool implements McpTool {

    private final MaterialManager materialManager;
    private final MaterialAccessManager materialAccessManager;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("add_file_access")
                .title("Give a person access to a file or folder")
                .description("Adds a workspace member to the access list of a file or a folder whose accessType is "
                             + "GRAINED, so that person can reach it. Fails for the other access types; "
                             + "set_file_access_type changes the type. Only the owner of the item, or a workspace owner "
                             + "or admin, can change the list. Adding an account that is already on the list changes "
                             + "nothing.")
                .input(McpSchemaGenerator.forInput(McpFileAccessInput.class))
                .output(McpSchemaGenerator.forType(McpFileAccessAcknowledgementView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.FILES_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpFileAccessInput input = args.bind(McpFileAccessInput.class);
        MaterialDto material = materialManager.retrieve(input.getMaterialId()).getMaterialDto();
        context.setWorkspaceId(material.getWorkspaceId());
        if (!MaterialAccessType.GRAINED.equals(material.getMaterialAccessType())) {
            return McpToolResult.error("mcp.error.file.access-list-needs-grained");
        }
        materialAccessManager.giveAccess(input.getMaterialId(), input.getAccountId());
        return McpToolResult.of(McpFileAccessAcknowledgementView.of(input.getMaterialId(), input.getAccountId()));
    }
}
