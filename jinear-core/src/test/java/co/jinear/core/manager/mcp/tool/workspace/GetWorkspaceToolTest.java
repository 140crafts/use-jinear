package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.workspace.WorkspaceManager;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpWorkspaceEnvelopeView;
import co.jinear.core.model.mcp.view.McpWorkspaceView;
import co.jinear.core.model.response.workspace.WorkspaceBaseResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GetWorkspaceToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceManager workspaceManager;

    private GetWorkspaceTool getWorkspaceTool;

    @BeforeEach
    void setUp() {
        getWorkspaceTool = new GetWorkspaceTool(workspaceManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = getWorkspaceTool.definition();

        assertThat(definition.getName()).isEqualTo("get_workspace");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_read_the_workspace_by_id_when_an_id_is_given() {
        WorkspaceBaseResponse response = response();
        when(workspaceManager.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","username":"ignored"}
                """);

        McpToolResult result = getWorkspaceTool.call(context, arguments);

        verify(workspaceManager, never()).retrieveWorkspaceWithUsername(anyString());
        McpWorkspaceView view = ((McpWorkspaceEnvelopeView) result.getStructuredContent()).getWorkspace();
        assertThat(view.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(view.getUsername()).isEqualTo("jinear-it");
        assertThat(view.getTitle()).isEqualTo("Jinear IT");
        assertThat(view.getTier()).isEqualTo("PRO");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_read_the_workspace_by_username_when_no_id_is_given() {
        WorkspaceBaseResponse response = response();
        when(workspaceManager.retrieveWorkspaceWithUsername("jinear-it")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"username":"jinear-it"}
                """);

        McpToolResult result = getWorkspaceTool.call(context, arguments);

        verify(workspaceManager, never()).retrieveWorkspaceWithId(anyString());
        McpWorkspaceView view = ((McpWorkspaceEnvelopeView) result.getStructuredContent()).getWorkspace();
        assertThat(view.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_return_error_when_neither_id_nor_username_is_given() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        McpToolResult result = getWorkspaceTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.workspace.identifier-required");
        verifyNoInteractions(workspaceManager);
    }

    private WorkspaceBaseResponse response() {
        WorkspaceDto workspace = new WorkspaceDto();
        workspace.setWorkspaceId(WORKSPACE_ID);
        workspace.setUsername("jinear-it");
        workspace.setTitle("Jinear IT");
        workspace.setTier(WorkspaceTier.PRO);
        WorkspaceBaseResponse response = new WorkspaceBaseResponse();
        response.setWorkspace(workspace);
        return response;
    }
}
