package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileDeleteAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DeleteFileToolTest extends BaseTest {

    private static final String FOLDER_ID = "folder-1";

    @Mock
    private MaterialOperationManager materialOperationManager;

    @Mock
    private MaterialManager materialManager;

    private DeleteFileTool deleteFileTool;

    @BeforeEach
    void setUp() {
        deleteFileTool = new DeleteFileTool(materialOperationManager, materialManager);
    }

    @Test
    void should_declare_a_destructive_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = deleteFileTool.definition();

        assertThat(definition.getName()).isEqualTo("delete_file");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isDestructiveHint()).isTrue();
        assertThat(definition.getInputSchema().getRequired()).containsExactly("materialId");
    }

    @Test
    void should_delete_the_item_and_acknowledge_it() {
        when(materialManager.retrieve(FOLDER_ID)).thenReturn(FileToolFixtures.retrieveResponse(FOLDER_ID, "Reports", MaterialType.FOLDER, MaterialAccessType.WORKSPACE_MEMBERS));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"folder-1"}
                """);

        McpToolResult result = deleteFileTool.call(context, arguments);

        verify(materialOperationManager).deletePermanent(FOLDER_ID);
        McpFileDeleteAcknowledgementView view = (McpFileDeleteAcknowledgementView) result.getStructuredContent();
        assertThat(view.getMaterialId()).isEqualTo(FOLDER_ID);
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(FileToolFixtures.WORKSPACE_ID);
    }

    @Test
    void should_not_delete_an_item_the_account_cannot_see() {
        when(materialManager.retrieve(FOLDER_ID)).thenThrow(new NotFoundException());
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"folder-1"}
                """);

        assertThatThrownBy(() -> deleteFileTool.call(context, arguments))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(materialOperationManager);
    }

    @Test
    void should_let_a_missing_change_access_surface() {
        when(materialManager.retrieve(FOLDER_ID)).thenReturn(FileToolFixtures.retrieveResponse(FOLDER_ID, "Reports", MaterialType.FOLDER, MaterialAccessType.WORKSPACE_MEMBERS));
        doThrow(new NoAccessException()).when(materialOperationManager).deletePermanent(FOLDER_ID);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"folder-1"}
                """);

        assertThatThrownBy(() -> deleteFileTool.call(context, arguments))
                .isInstanceOf(NoAccessException.class);
    }
}
