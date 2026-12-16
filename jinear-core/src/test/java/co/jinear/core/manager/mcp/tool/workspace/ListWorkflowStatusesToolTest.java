package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.team.TeamWorkflowStatusManager;
import co.jinear.core.model.dto.team.workflow.GroupedTeamWorkflowStatusListDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpWorkflowStatusView;
import co.jinear.core.model.response.team.TeamWorkflowStatusListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.HashMap;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListWorkflowStatusesToolTest extends BaseTest {

    private static final String TEAM_ID = "team-1";

    @Mock
    private TeamWorkflowStatusManager teamWorkflowStatusManager;

    private ListWorkflowStatusesTool listWorkflowStatusesTool;

    @BeforeEach
    void setUp() {
        listWorkflowStatusesTool = new ListWorkflowStatusesTool(teamWorkflowStatusManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = listWorkflowStatusesTool.definition();

        assertThat(definition.getName()).isEqualTo("list_workflow_statuses");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_flatten_the_groups_in_board_order_with_unordered_statuses_last() {
        TeamWorkflowStatusDto done = status("status-done", TeamWorkflowStateGroup.COMPLETED, 3);
        TeamWorkflowStatusDto backlog = status("status-backlog", TeamWorkflowStateGroup.BACKLOG, 1);
        TeamWorkflowStatusDto unordered = status("status-unordered", TeamWorkflowStateGroup.STARTED, null);
        TeamWorkflowStatusDto started = status("status-started", TeamWorkflowStateGroup.STARTED, 2);
        HashMap<TeamWorkflowStateGroup, List<TeamWorkflowStatusDto>> grouped = new HashMap<>();
        grouped.put(TeamWorkflowStateGroup.COMPLETED, List.of(done));
        grouped.put(TeamWorkflowStateGroup.STARTED, List.of(unordered, started));
        grouped.put(TeamWorkflowStateGroup.BACKLOG, List.of(backlog));
        GroupedTeamWorkflowStatusListDto groupedDto = new GroupedTeamWorkflowStatusListDto();
        groupedDto.setGroupedTeamWorkflowStatuses(grouped);
        TeamWorkflowStatusListingResponse response = new TeamWorkflowStatusListingResponse();
        response.setGroupedTeamWorkflowStatusListDto(groupedDto);
        when(teamWorkflowStatusManager.retrieveAllFromTeam(TEAM_ID)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"teamId":"team-1"}
                """);

        McpToolResult result = listWorkflowStatusesTool.call(context, arguments);

        McpListView<McpWorkflowStatusView> view = (McpListView<McpWorkflowStatusView>) result.getStructuredContent();
        assertThat(view.getItems())
                .extracting(McpWorkflowStatusView::getWorkflowStatusId, McpWorkflowStatusView::getStateGroup, McpWorkflowStatusView::getOrder)
                .containsExactly(
                        tuple("status-backlog", "BACKLOG", 1),
                        tuple("status-started", "STARTED", 2),
                        tuple("status-done", "COMPLETED", 3),
                        tuple("status-unordered", "STARTED", null));
    }

    @Test
    void should_throw_mcp_tool_exception_when_team_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listWorkflowStatusesTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("teamId");
                });

        verifyNoInteractions(teamWorkflowStatusManager);
    }

    private TeamWorkflowStatusDto status(String statusId, TeamWorkflowStateGroup group, Integer order) {
        TeamWorkflowStatusDto status = new TeamWorkflowStatusDto();
        status.setTeamWorkflowStatusId(statusId);
        status.setTeamId(TEAM_ID);
        status.setName(statusId);
        status.setWorkflowStateGroup(group);
        status.setOrder(order);
        return status;
    }
}
