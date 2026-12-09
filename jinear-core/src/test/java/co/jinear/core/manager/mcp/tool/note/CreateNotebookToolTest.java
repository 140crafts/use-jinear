package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.notebook.NotebookOperationManager;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNotebookAcknowledgementView;
import co.jinear.core.model.request.notebook.NotebookInitializeRequest;
import co.jinear.core.model.response.notebook.NotebookInitializeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateNotebookToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";

    @Mock
    private NotebookOperationManager notebookOperationManager;

    private CreateNotebookTool createNotebookTool;

    @BeforeEach
    void setUp() {
        createNotebookTool = new CreateNotebookTool(notebookOperationManager);
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_notes_write_scope() {
        McpToolDefinition definition = createNotebookTool.definition();

        assertThat(definition.getName()).isEqualTo("create_notebook");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_create_notebook_with_the_given_visibility() {
        NotebookInitializeResponse response = new NotebookInitializeResponse();
        response.setNotebookId(NOTEBOOK_ID);
        when(notebookOperationManager.initialize(any(NotebookInitializeRequest.class), eq(WORKSPACE_ID))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","title":"Plans","description":"Quarter plans","visibility":"PRIVATE"}
                """);

        McpToolResult result = createNotebookTool.call(context, arguments);

        ArgumentCaptor<NotebookInitializeRequest> requestCaptor = ArgumentCaptor.forClass(NotebookInitializeRequest.class);
        verify(notebookOperationManager).initialize(requestCaptor.capture(), eq(WORKSPACE_ID));
        NotebookInitializeRequest request = requestCaptor.getValue();
        assertThat(request.getTitle()).isEqualTo("Plans");
        assertThat(request.getDescription()).isEqualTo("Quarter plans");
        assertThat(request.getVisibility()).isEqualTo(NotebookVisibilityType.PRIVATE);
        McpNotebookAcknowledgementView view = (McpNotebookAcknowledgementView) result.getStructuredContent();
        assertThat(view.getNotebookId()).isEqualTo(NOTEBOOK_ID);
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_keep_workspace_visibility_when_no_visibility_is_given() {
        NotebookInitializeResponse response = new NotebookInitializeResponse();
        response.setNotebookId(NOTEBOOK_ID);
        when(notebookOperationManager.initialize(any(NotebookInitializeRequest.class), eq(WORKSPACE_ID))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","title":"Plans"}
                """);

        createNotebookTool.call(context, arguments);

        ArgumentCaptor<NotebookInitializeRequest> requestCaptor = ArgumentCaptor.forClass(NotebookInitializeRequest.class);
        verify(notebookOperationManager).initialize(requestCaptor.capture(), eq(WORKSPACE_ID));
        assertThat(requestCaptor.getValue().getVisibility()).isEqualTo(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
    }

    @Test
    void should_throw_mcp_tool_exception_when_title_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        assertThatThrownBy(() -> createNotebookTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("title");
                });

        verifyNoInteractions(notebookOperationManager);
    }
}
