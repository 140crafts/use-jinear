package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.project.ProjectMemberManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpListProjectMembersInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.mcp.view.McpProjectMemberView;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ListProjectMembersTool implements McpTool {

    private final ProjectMemberManager projectMemberManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("list_project_members")
                .title("List project members")
                .description("Lists project members with their account ids, one row for each membership, sorted by project and then by username. "
                             + "With a projectId it lists that one project, for example the project of a task from get_task; without it, "
                             + "every project the signed in account is in. The assignee and the collaborators of a task must be members of its project.")
                .input(McpSchemaGenerator.forInput(McpListProjectMembersInput.class))
                .output(McpSchemaGenerator.page(McpProjectMemberView.class, "Project memberships, sorted by project and then by username."))
                .readOnly()
                .scopes(OauthScope.WORKSPACE_READ)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpListProjectMembersInput input = args.bind(McpListProjectMembersInput.class);
        context.setWorkspaceId(input.getWorkspaceId());
        PageDto<ProjectMemberDto> page = retrieveMembersOfOneProjectOrOfEveryProjectOfAccount(input, args.page()).getProjectMemberDtoList();
        return McpToolResult.of(McpPageView.of(page, mcpViewConverter::projectMember));
    }

    private ProjectMemberListingResponse retrieveMembersOfOneProjectOrOfEveryProjectOfAccount(McpListProjectMembersInput input, int page) {
        if (StringUtils.isBlank(input.getProjectId())) {
            return projectMemberManager.retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(input.getWorkspaceId(), page);
        }
        return projectMemberManager.retrieveMembersOfProjectInWorkspace(input.getWorkspaceId(), input.getProjectId(), page);
    }
}
