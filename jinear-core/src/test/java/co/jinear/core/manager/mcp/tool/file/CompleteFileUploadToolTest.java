package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpRealCatalog;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CompleteFileUploadToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MATERIAL_ID = "material-1";
    private static final String DOWNLOAD_URL = "https://api.jinear.co/v1/material/media/material-1";

    @Mock
    private MaterialOperationManager materialOperationManager;

    private CompleteFileUploadTool completeFileUploadTool;

    @BeforeEach
    void setUp() {
        McpLinkConverter mcpLinkConverter = new McpLinkConverter(McpRealCatalog.oauthProperties());
        completeFileUploadTool = new CompleteFileUploadTool(materialOperationManager, new McpViewConverter(), mcpLinkConverter);
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = completeFileUploadTool.definition();

        assertThat(definition.getName()).isEqualTo("complete_file_upload");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getInputSchema().getRequired()).containsExactlyInAnyOrder("workspaceId", "materialId");
    }

    @Test
    void should_complete_the_upload_and_return_the_file_with_its_download_url() {
        when(materialOperationManager.completeFileUpload(WORKSPACE_ID, MATERIAL_ID)).thenReturn(completedFile());
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","materialId":"material-1"}
                """);

        McpToolResult result = completeFileUploadTool.call(context, arguments);

        McpFileAcknowledgementView view = (McpFileAcknowledgementView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(view.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(view.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(view.getName()).isEqualTo("report.pdf");
        assertThat(view.getParentMaterialId()).isEqualTo("folder-1");
        assertThat(view.getAccessType()).isEqualTo("WORKSPACE_MEMBERS");
        assertThat(view.getContentType()).isEqualTo("application/pdf");
        assertThat(view.getSize()).isEqualTo(2048L);
        assertThat(view.getUrl()).isEqualTo(DOWNLOAD_URL);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_let_the_business_error_through_when_the_file_is_not_in_storage() {
        when(materialOperationManager.completeFileUpload(WORKSPACE_ID, MATERIAL_ID)).thenThrow(new BusinessException("media.upload.file-not-in-storage"));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","materialId":"material-1"}
                """);

        assertThatThrownBy(() -> completeFileUploadTool.call(context, arguments))
                .isInstanceOf(BusinessException.class)
                .hasMessage("media.upload.file-not-in-storage");
    }

    @Test
    void should_throw_mcp_tool_exception_when_material_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        assertThatThrownBy(() -> completeFileUploadTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("materialId");
                });

        verifyNoInteractions(materialOperationManager);
    }

    private MaterialDto completedFile() {
        AccessibleMediaDto media = new AccessibleMediaDto();
        media.setContentType("application/pdf");
        media.setSize(2048L);
        MaterialDto material = new MaterialDto();
        material.setMaterialId(MATERIAL_ID);
        material.setWorkspaceId(WORKSPACE_ID);
        material.setName("report.pdf");
        material.setParentMaterialId("folder-1");
        material.setMaterialType(MaterialType.FILE);
        material.setMaterialAccessType(MaterialAccessType.WORKSPACE_MEMBERS);
        material.setMedia(media);
        return material;
    }
}
