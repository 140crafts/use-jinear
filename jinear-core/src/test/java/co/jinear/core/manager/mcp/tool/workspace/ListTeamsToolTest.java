package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.project.ProjectRetrieveManager;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpTeamView;
import co.jinear.core.model.response.team.TeamListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListTeamsToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private ProjectRetrieveManager projectRetrieveManager;

    private ListTeamsTool listTeamsTool;

    @BeforeEach
    void setUp() {
        listTeamsTool = new ListTeamsTool(projectRetrieveManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = listTeamsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_teams");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_teams_of_the_workspace() {
        TeamDto team = new TeamDto();
        team.setTeamId("team-1");
        team.setWorkspaceId(WORKSPACE_ID);
        team.setName("Engineering");
        team.setUsername("engineering");
        team.setTag("ENG");
        team.setTaskVisibility(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        team.setTeamState(ProjectStateType.ACTIVE);
        TeamListingResponse response = new TeamListingResponse();
        response.setTeamDtoList(List.of(team));
        when(projectRetrieveManager.retrieveWorkspaceProjects(WORKSPACE_ID)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        McpToolResult result = listTeamsTool.call(context, arguments);

        McpListView<McpTeamView> view = (McpListView<McpTeamView>) result.getStructuredContent();
        McpTeamView item = view.getItems().getFirst();
        assertThat(view.getCount()).isEqualTo(1);
        assertThat(item.getTeamId()).isEqualTo("team-1");
        assertThat(item.getName()).isEqualTo("Engineering");
        assertThat(item.getTag()).isEqualTo("ENG");
        assertThat(item.getTaskVisibility()).isEqualTo("VISIBLE_TO_ALL_PROJECT_MEMBERS");
        assertThat(item.getTeamState()).isEqualTo("ACTIVE");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listTeamsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(projectRetrieveManager);
    }
}
