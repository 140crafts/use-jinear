package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.notebook.NotebookListingManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNotebookView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.response.notebook.NotebookListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListNotebooksToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private NotebookListingManager notebookListingManager;

    private ListNotebooksTool listNotebooksTool;

    @BeforeEach
    void setUp() {
        listNotebooksTool = new ListNotebooksTool(notebookListingManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_notes_read_scope() {
        McpToolDefinition definition = listNotebooksTool.definition();

        assertThat(definition.getName()).isEqualTo("list_notebooks");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_notebooks_of_the_workspace_for_the_page() {
        NotebookDto notebook = new NotebookDto();
        notebook.setNotebookId("notebook-1");
        notebook.setWorkspaceId(WORKSPACE_ID);
        notebook.setTitle("Plans");
        notebook.setDescription("Quarter plans");
        notebook.setVisibility(NotebookVisibilityType.SHARED);
        NotebookListingResponse response = new NotebookListingResponse();
        response.setNotebookDtoPageDto(new PageDto<>(new PageImpl<>(List.of(notebook))));
        when(notebookListingManager.listWorkspaceNotebooks(WORKSPACE_ID, 2)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","page":2}
                """);

        McpToolResult result = listNotebooksTool.call(context, arguments);

        McpPageView<McpNotebookView> view = (McpPageView<McpNotebookView>) result.getStructuredContent();
        McpNotebookView item = view.getItems().getFirst();
        assertThat(item.getNotebookId()).isEqualTo("notebook-1");
        assertThat(item.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(item.getTitle()).isEqualTo("Plans");
        assertThat(item.getDescription()).isEqualTo("Quarter plans");
        assertThat(item.getVisibility()).isEqualTo("SHARED");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_page_is_negative() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","page":-1}
                """);

        assertThatThrownBy(() -> listNotebooksTool.call(context, arguments))
                .isInstanceOf(McpToolException.class)
                .hasMessage("mcp.error.argument.page");

        verifyNoInteractions(notebookListingManager);
    }
}
