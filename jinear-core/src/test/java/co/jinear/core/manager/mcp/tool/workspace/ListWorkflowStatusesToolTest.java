package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.project.ProjectWorkflowStatusManager;
import co.jinear.core.model.dto.project.workflow.GroupedProjectWorkflowStatusListDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpWorkflowStatusView;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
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

    private static final String PROJECT_ID = "project-1";

    @Mock
    private ProjectWorkflowStatusManager projectWorkflowStatusManager;

    private ListWorkflowStatusesTool listWorkflowStatusesTool;

    @BeforeEach
    void setUp() {
        listWorkflowStatusesTool = new ListWorkflowStatusesTool(projectWorkflowStatusManager, new McpViewConverter());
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
        ProjectWorkflowStatusDto done = status("status-done", ProjectWorkflowStateGroup.COMPLETED, 3);
        ProjectWorkflowStatusDto backlog = status("status-backlog", ProjectWorkflowStateGroup.BACKLOG, 1);
        ProjectWorkflowStatusDto unordered = status("status-unordered", ProjectWorkflowStateGroup.STARTED, null);
        ProjectWorkflowStatusDto started = status("status-started", ProjectWorkflowStateGroup.STARTED, 2);
        HashMap<ProjectWorkflowStateGroup, List<ProjectWorkflowStatusDto>> grouped = new HashMap<>();
        grouped.put(ProjectWorkflowStateGroup.COMPLETED, List.of(done));
        grouped.put(ProjectWorkflowStateGroup.STARTED, List.of(unordered, started));
        grouped.put(ProjectWorkflowStateGroup.BACKLOG, List.of(backlog));
        GroupedProjectWorkflowStatusListDto groupedDto = new GroupedProjectWorkflowStatusListDto();
        groupedDto.setGroupedProjectWorkflowStatuses(grouped);
        ProjectWorkflowStatusListingResponse response = new ProjectWorkflowStatusListingResponse();
        response.setGroupedProjectWorkflowStatusListDto(groupedDto);
        when(projectWorkflowStatusManager.retrieveAllFromProject(PROJECT_ID)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"projectId":"project-1"}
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
    void should_throw_mcp_tool_exception_when_project_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listWorkflowStatusesTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("projectId");
                });

        verifyNoInteractions(projectWorkflowStatusManager);
    }

    private ProjectWorkflowStatusDto status(String statusId, ProjectWorkflowStateGroup group, Integer order) {
        ProjectWorkflowStatusDto status = new ProjectWorkflowStatusDto();
        status.setProjectWorkflowStatusId(statusId);
        status.setProjectId(PROJECT_ID);
        status.setName(statusId);
        status.setWorkflowStateGroup(group);
        status.setOrder(order);
        return status;
    }
}
