package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileView;
import co.jinear.core.model.request.material.MaterialRenameRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RenameFileToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MATERIAL_ID = "material-1";

    @Mock
    private MaterialOperationManager materialOperationManager;

    @Mock
    private MaterialManager materialManager;

    private RenameFileTool renameFileTool;

    @BeforeEach
    void setUp() {
        renameFileTool = new RenameFileTool(materialOperationManager, materialManager, new McpViewConverter());
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = renameFileTool.definition();

        assertThat(definition.getName()).isEqualTo("rename_file");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isDestructiveHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
        assertThat(definition.getInputSchema().getRequired()).containsExactlyInAnyOrder("materialId", "name");
    }

    @Test
    void should_rename_the_item_and_return_it_as_read_after_the_rename() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "renamed.pdf", MaterialType.FILE, MaterialAccessType.OWNER_ONLY));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","name":"renamed.pdf"}
                """);

        McpToolResult result = renameFileTool.call(context, arguments);

        ArgumentCaptor<MaterialRenameRequest> requestCaptor = ArgumentCaptor.forClass(MaterialRenameRequest.class);
        verify(materialOperationManager).rename(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(requestCaptor.getValue().getNewName()).isEqualTo("renamed.pdf");
        McpFileView view = (McpFileView) result.getStructuredContent();
        assertThat(view.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(view.getName()).isEqualTo("renamed.pdf");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_let_a_missing_change_access_surface_and_not_read_the_item() {
        doThrow(new NoAccessException()).when(materialOperationManager).rename(any(MaterialRenameRequest.class));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","name":"renamed.pdf"}
                """);

        assertThatThrownBy(() -> renameFileTool.call(context, arguments))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(materialManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_name_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1"}
                """);

        assertThatThrownBy(() -> renameFileTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("name");
                });

        verifyNoInteractions(materialOperationManager, materialManager);
    }
}
