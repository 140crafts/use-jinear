package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AddFileAccessToolTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";
    private static final String MEMBER_ACCOUNT_ID = "account-2";

    @Mock
    private MaterialManager materialManager;

    @Mock
    private MaterialAccessManager materialAccessManager;

    private AddFileAccessTool addFileAccessTool;

    @BeforeEach
    void setUp() {
        addFileAccessTool = new AddFileAccessTool(materialManager, materialAccessManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = addFileAccessTool.definition();

        assertThat(definition.getName()).isEqualTo("add_file_access");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
        assertThat(definition.getInputSchema().getRequired()).containsExactlyInAnyOrder("materialId", "accountId");
    }

    @Test
    void should_give_access_on_a_grained_item() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "report.pdf", MaterialType.FILE, MaterialAccessType.GRAINED));
        McpToolContext context = McpToolFixtures.context();

        McpToolResult result = addFileAccessTool.call(context, arguments());

        verify(materialAccessManager).giveAccess(MATERIAL_ID, MEMBER_ACCOUNT_ID);
        McpFileAccessAcknowledgementView view = (McpFileAccessAcknowledgementView) result.getStructuredContent();
        assertThat(view.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(view.getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(FileToolFixtures.WORKSPACE_ID);
    }

    @Test
    void should_return_error_and_not_give_access_when_the_item_is_not_grained() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "report.pdf", MaterialType.FILE, MaterialAccessType.WORKSPACE_MEMBERS));
        McpToolContext context = McpToolFixtures.context();

        McpToolResult result = addFileAccessTool.call(context, arguments());

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.file.access-list-needs-grained");
        verifyNoInteractions(materialAccessManager);
    }

    @Test
    void should_let_an_account_outside_the_workspace_surface() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "report.pdf", MaterialType.FILE, MaterialAccessType.GRAINED));
        doThrow(new BusinessException("workspace.material.access-account-not-a-member")).when(materialAccessManager).giveAccess(MATERIAL_ID, MEMBER_ACCOUNT_ID);
        McpToolContext context = McpToolFixtures.context();

        assertThatThrownBy(() -> addFileAccessTool.call(context, arguments()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.material.access-account-not-a-member");
    }

    private McpToolArguments arguments() {
        return McpToolFixtures.arguments("""
                {"materialId":"material-1","accountId":"account-2"}
                """);
    }
}
