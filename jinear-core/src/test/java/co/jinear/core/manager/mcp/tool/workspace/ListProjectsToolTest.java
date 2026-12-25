package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.project.ProjectRetrieveManager;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpProjectView;
import co.jinear.core.model.response.project.ProjectListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListProjectsToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private ProjectRetrieveManager projectRetrieveManager;

    private ListProjectsTool listProjectsTool;

    @BeforeEach
    void setUp() {
        listProjectsTool = new ListProjectsTool(projectRetrieveManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = listProjectsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_projects");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_projects_of_the_workspace() {
        ProjectDto project = new ProjectDto();
        project.setProjectId("project-1");
        project.setWorkspaceId(WORKSPACE_ID);
        project.setName("Engineering");
        project.setUsername("engineering");
        project.setTag("ENG");
        project.setTaskVisibility(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        project.setProjectState(ProjectStateType.ACTIVE);
        ProjectListingResponse response = new ProjectListingResponse();
        response.setProjectDtoList(List.of(project));
        when(projectRetrieveManager.retrieveWorkspaceProjects(WORKSPACE_ID)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        McpToolResult result = listProjectsTool.call(context, arguments);

        McpListView<McpProjectView> view = (McpListView<McpProjectView>) result.getStructuredContent();
        McpProjectView item = view.getItems().getFirst();
        assertThat(view.getCount()).isEqualTo(1);
        assertThat(item.getProjectId()).isEqualTo("project-1");
        assertThat(item.getName()).isEqualTo("Engineering");
        assertThat(item.getTag()).isEqualTo("ENG");
        assertThat(item.getTaskVisibility()).isEqualTo("VISIBLE_TO_ALL_PROJECT_MEMBERS");
        assertThat(item.getProjectState()).isEqualTo("ACTIVE");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listProjectsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(projectRetrieveManager);
    }
}
