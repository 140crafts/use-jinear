package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.project.ProjectMemberManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpListTeamMembersInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.mcp.view.McpTeamMemberView;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ListTeamMembersTool implements McpTool {

    private final ProjectMemberManager projectMemberManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("list_team_members")
                .title("List team members")
                .description("Lists team members with their account ids, one row for each membership, sorted by team and then by username. "
                             + "With a teamId it lists that one team, for example the team of a task from get_task; without it, "
                             + "every team the signed in account is in. The assignee and the collaborators of a task must be members of its team.")
                .input(McpSchemaGenerator.forInput(McpListTeamMembersInput.class))
                .output(McpSchemaGenerator.page(McpTeamMemberView.class, "Team memberships, sorted by team and then by username."))
                .readOnly()
                .scopes(OauthScope.WORKSPACE_READ)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpListTeamMembersInput input = args.bind(McpListTeamMembersInput.class);
        context.setWorkspaceId(input.getWorkspaceId());
        PageDto<TeamMemberDto> page = retrieveMembersOfOneTeamOrOfEveryTeamOfAccount(input, args.page()).getTeamMemberDtoList();
        return McpToolResult.of(McpPageView.of(page, mcpViewConverter::teamMember));
    }

    private TeamMemberListingResponse retrieveMembersOfOneTeamOrOfEveryTeamOfAccount(McpListTeamMembersInput input, int page) {
        if (StringUtils.isBlank(input.getTeamId())) {
            return projectMemberManager.retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(input.getWorkspaceId(), page);
        }
        return projectMemberManager.retrieveMembersOfProjectInWorkspace(input.getWorkspaceId(), input.getTeamId(), page);
    }
}
