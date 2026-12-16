package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.workspace.WorkspaceManager;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpWorkspaceMembershipView;
import co.jinear.core.model.response.workspace.AccountWorkspacesResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ListWorkspacesToolTest extends BaseTest {

    @Mock
    private WorkspaceManager workspaceManager;

    private ListWorkspacesTool listWorkspacesTool;

    @BeforeEach
    void setUp() {
        listWorkspacesTool = new ListWorkspacesTool(workspaceManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = listWorkspacesTool.definition();

        assertThat(definition.getName()).isEqualTo("list_workspaces");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_workspaces_of_the_token_account_with_its_role() {
        WorkspaceDto workspace = new WorkspaceDto();
        workspace.setWorkspaceId("workspace-1");
        workspace.setUsername("jinear-it");
        workspace.setTitle("Jinear IT");
        workspace.setTier(WorkspaceTier.BASIC);
        DetailedWorkspaceMemberDto membership = new DetailedWorkspaceMemberDto();
        membership.setWorkspace(workspace);
        membership.setRole(WorkspaceAccountRoleType.OWNER);
        AccountWorkspacesResponse response = new AccountWorkspacesResponse();
        response.setWorkspaces(List.of(membership));
        when(workspaceManager.retrieveAccountWorkspacesInternal(McpToolFixtures.ACCOUNT_ID)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        McpToolResult result = listWorkspacesTool.call(context, arguments);

        McpListView<McpWorkspaceMembershipView> view = (McpListView<McpWorkspaceMembershipView>) result.getStructuredContent();
        McpWorkspaceMembershipView item = view.getItems().getFirst();
        assertThat(view.getCount()).isEqualTo(1);
        assertThat(item.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(item.getUsername()).isEqualTo("jinear-it");
        assertThat(item.getTitle()).isEqualTo("Jinear IT");
        assertThat(item.getTier()).isEqualTo("BASIC");
        assertThat(item.getRole()).isEqualTo("OWNER");
        assertThat(context.getWorkspaceId()).isNull();
    }
}
