package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.material.MaterialAccessManager;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialAccessDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpListFileAccessInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileAccessView;
import co.jinear.core.model.mcp.view.McpPageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ListFileAccessTool implements McpTool {

    private final MaterialManager materialManager;
    private final MaterialAccessManager materialAccessManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("list_file_access")
                .title("List who has access to a file or folder")
                .description("Lists the accounts on the access list of a file or a folder, oldest first. The list "
                             + "decides who can reach the item only when its accessType is GRAINED; for the other access "
                             + "types it is empty.")
                .input(McpSchemaGenerator.forInput(McpListFileAccessInput.class))
                .output(McpSchemaGenerator.page(McpFileAccessView.class, "Accounts on the access list."))
                .readOnly()
                .scopes(OauthScope.FILES_READ)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpListFileAccessInput input = args.bind(McpListFileAccessInput.class);
        MaterialDto material = materialManager.retrieve(input.getMaterialId()).getMaterialDto();
        context.setWorkspaceId(material.getWorkspaceId());
        PageDto<MaterialAccessDto> page = materialAccessManager.accessList(input.getMaterialId(), args.page())
                .getMaterialAccessDtoPageDto();
        return McpToolResult.of(McpPageView.of(page, mcpViewConverter::fileAccess));
    }
}
