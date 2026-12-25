package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.manager.material.MaterialAccessManager;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileAccessAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoveFileAccessToolTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";

    @Mock
    private MaterialManager materialManager;

    @Mock
    private MaterialAccessManager materialAccessManager;

    private RemoveFileAccessTool removeFileAccessTool;

    @BeforeEach
    void setUp() {
        removeFileAccessTool = new RemoveFileAccessTool(materialManager, materialAccessManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = removeFileAccessTool.definition();

        assertThat(definition.getName()).isEqualTo("remove_file_access");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isDestructiveHint()).isFalse();
        assertThat(definition.getInputSchema().getRequired()).containsExactlyInAnyOrder("materialId", "accountId");
    }

    @Test
    void should_revoke_access_and_acknowledge_it() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "report.pdf", MaterialType.FILE, MaterialAccessType.GRAINED));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","accountId":"account-2"}
                """);

        McpToolResult result = removeFileAccessTool.call(context, arguments);

        verify(materialAccessManager).revokeAccess(MATERIAL_ID, "account-2");
        McpFileAccessAcknowledgementView view = (McpFileAccessAcknowledgementView) result.getStructuredContent();
        assertThat(view.getAccountId()).isEqualTo("account-2");
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(FileToolFixtures.WORKSPACE_ID);
    }

    @Test
    void should_let_the_owner_removal_refusal_surface() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "report.pdf", MaterialType.FILE, MaterialAccessType.GRAINED));
        doThrow(new NotValidException()).when(materialAccessManager).revokeAccess(MATERIAL_ID, FileToolFixtures.OWNER_ACCOUNT_ID);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","accountId":"account-owner"}
                """);

        assertThatThrownBy(() -> removeFileAccessTool.call(context, arguments))
                .isInstanceOf(NotValidException.class);
    }
}
