package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.mcp.tool.McpRealCatalog;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileLinkView;
import co.jinear.core.model.response.material.MaterialRetrieveResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GetFileLinkToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private MaterialManager materialManager;

    private GetFileLinkTool getFileLinkTool;

    @BeforeEach
    void setUp() {
        McpLinkConverter mcpLinkConverter = new McpLinkConverter(McpRealCatalog.oauthProperties());
        getFileLinkTool = new GetFileLinkTool(materialManager, mcpLinkConverter);
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_files_read_scope() {
        McpToolDefinition definition = getFileLinkTool.definition();

        assertThat(definition.getName()).isEqualTo("get_file_link");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_return_the_media_endpoint_of_a_file() {
        MaterialRetrieveResponse response = material("file-1", MaterialType.FILE);
        when(materialManager.retrieve("file-1")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"file-1"}
                """);

        McpToolResult result = getFileLinkTool.call(context, arguments);

        McpFileLinkView view = (McpFileLinkView) result.getStructuredContent();
        assertThat(view.getMaterialId()).isEqualTo("file-1");
        assertThat(view.getUrl()).isEqualTo("https://api.jinear.co/v1/material/media/file-1");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_return_error_when_the_material_is_a_folder() {
        MaterialRetrieveResponse response = material("folder-1", MaterialType.FOLDER);
        when(materialManager.retrieve("folder-1")).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"folder-1"}
                """);

        McpToolResult result = getFileLinkTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.file.is-folder");
    }

    @Test
    void should_let_a_missing_or_hidden_material_surface_as_not_found() {
        when(materialManager.retrieve("notebook-1")).thenThrow(new NotFoundException());
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"notebook-1"}
                """);

        assertThatThrownBy(() -> getFileLinkTool.call(context, arguments))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_throw_mcp_tool_exception_when_material_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> getFileLinkTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("materialId");
                });

        verifyNoInteractions(materialManager);
    }

    private MaterialRetrieveResponse material(String materialId, MaterialType materialType) {
        MaterialDto material = new MaterialDto();
        material.setMaterialId(materialId);
        material.setWorkspaceId(WORKSPACE_ID);
        material.setMaterialType(materialType);
        MaterialRetrieveResponse response = new MaterialRetrieveResponse();
        response.setMaterialDto(material);
        return response;
    }
}
