package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.project.ProjectRetrieveManager;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpProjectView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import co.jinear.core.model.mcp.input.McpListProjectsInput;

@Service
@RequiredArgsConstructor
public class ListProjectsTool implements McpTool {

    private final ProjectRetrieveManager projectRetrieveManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("list_projects")
                .title("List projects in a workspace")
                .description("Lists the projects inside a workspace. Tasks and boards belong to a project, so a projectId from here "
                             + "is needed before creating a task or reading a project's board.")
                .input(McpSchemaGenerator.forInput(McpListProjectsInput.class))
                .output(McpSchemaGenerator.list(McpProjectView.class, "Projects in this workspace."))
                .readOnly()
                .scopes(OauthScope.WORKSPACE_READ)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpListProjectsInput input = args.bind(McpListProjectsInput.class);
        context.setWorkspaceId(input.getWorkspaceId());
        List<ProjectDto> projects = projectRetrieveManager.retrieveWorkspaceProjects(input.getWorkspaceId()).getProjectDtoList();
        return McpToolResult.of(McpListView.of(projects, mcpViewConverter::project));
    }
}
