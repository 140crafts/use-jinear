package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SetFileAccessTypeToolTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";

    @Mock
    private MaterialOperationManager materialOperationManager;

    @Mock
    private MaterialManager materialManager;

    private SetFileAccessTypeTool setFileAccessTypeTool;

    @BeforeEach
    void setUp() {
        setFileAccessTypeTool = new SetFileAccessTypeTool(materialOperationManager, materialManager, new McpViewConverter());
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = setFileAccessTypeTool.definition();

        assertThat(definition.getName()).isEqualTo("set_file_access_type");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
        assertThat(definition.getInputSchema().getRequired()).containsExactlyInAnyOrder("materialId", "accessType");
    }

    @Test
    void should_update_the_access_type_and_return_the_item_with_the_new_type() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "report.pdf", MaterialType.FILE, MaterialAccessType.GRAINED));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","accessType":"GRAINED"}
                """);

        McpToolResult result = setFileAccessTypeTool.call(context, arguments);

        verify(materialOperationManager).updateAccessType(MATERIAL_ID, MaterialAccessType.GRAINED);
        McpFileView view = (McpFileView) result.getStructuredContent();
        assertThat(view.getAccessType()).isEqualTo("GRAINED");
        assertThat(context.getWorkspaceId()).isEqualTo(FileToolFixtures.WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_for_an_unknown_access_type() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","accessType":"PUBLIC"}
                """);

        assertThatThrownBy(() -> setFileAccessTypeTool.call(context, arguments))
                .isInstanceOf(McpToolException.class);

        verifyNoInteractions(materialOperationManager, materialManager);
    }
}
