package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileView;
import co.jinear.core.model.request.material.MaterialMoveRequest;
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

class MoveFileToolTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";
    private static final String FOLDER_ID = "folder-1";

    @Mock
    private MaterialOperationManager materialOperationManager;

    @Mock
    private MaterialManager materialManager;

    private MoveFileTool moveFileTool;

    @BeforeEach
    void setUp() {
        moveFileTool = new MoveFileTool(materialOperationManager, materialManager, new McpViewConverter());
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = moveFileTool.definition();

        assertThat(definition.getName()).isEqualTo("move_file");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
        assertThat(definition.getInputSchema().getRequired()).containsExactly("materialId");
    }

    @Test
    void should_move_the_item_into_the_folder_and_return_its_new_parent() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, FOLDER_ID, MaterialAccessType.OWNER_ONLY));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","parentFolderId":"folder-1"}
                """);

        McpToolResult result = moveFileTool.call(context, arguments);

        MaterialMoveRequest request = captureMoveRequest();
        assertThat(request.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(request.getParentMaterialId()).isEqualTo(FOLDER_ID);
        McpFileView view = (McpFileView) result.getStructuredContent();
        assertThat(view.getParentMaterialId()).isEqualTo(FOLDER_ID);
        assertThat(context.getWorkspaceId()).isEqualTo(FileToolFixtures.WORKSPACE_ID);
    }

    @Test
    void should_move_the_item_to_the_root_when_parent_folder_id_is_left_out() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, null, MaterialAccessType.OWNER_ONLY));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1"}
                """);

        McpToolResult result = moveFileTool.call(context, arguments);

        assertThat(captureMoveRequest().getParentMaterialId()).isNull();
        assertThat(((McpFileView) result.getStructuredContent()).getParentMaterialId()).isNull();
    }

    @Test
    void should_let_a_move_into_itself_surface_and_not_read_the_item() {
        doThrow(new BusinessException("workspace.material.cannot-move-into-itself")).when(materialOperationManager).moveTo(any(MaterialMoveRequest.class));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"folder-1","parentFolderId":"folder-1"}
                """);

        assertThatThrownBy(() -> moveFileTool.call(context, arguments))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.material.cannot-move-into-itself");

        verifyNoInteractions(materialManager);
    }

    private MaterialMoveRequest captureMoveRequest() {
        ArgumentCaptor<MaterialMoveRequest> requestCaptor = ArgumentCaptor.forClass(MaterialMoveRequest.class);
        verify(materialOperationManager).moveTo(requestCaptor.capture());
        return requestCaptor.getValue();
    }
}
