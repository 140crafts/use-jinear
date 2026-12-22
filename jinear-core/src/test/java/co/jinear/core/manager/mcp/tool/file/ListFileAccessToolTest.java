package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.material.MaterialAccessManager;
import co.jinear.core.manager.material.MaterialManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.material.MaterialAccessDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileAccessView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.response.material.MaterialAccessPaginatedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ListFileAccessToolTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";

    @Mock
    private MaterialManager materialManager;

    @Mock
    private MaterialAccessManager materialAccessManager;

    private ListFileAccessTool listFileAccessTool;

    @BeforeEach
    void setUp() {
        listFileAccessTool = new ListFileAccessTool(materialManager, materialAccessManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_files_read_scope() {
        McpToolDefinition definition = listFileAccessTool.definition();

        assertThat(definition.getName()).isEqualTo("list_file_access");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
        assertThat(definition.getInputSchema().getRequired()).containsExactly("materialId");
    }

    @Test
    void should_list_the_accounts_on_the_access_list_of_the_requested_page() {
        when(materialManager.retrieve(MATERIAL_ID)).thenReturn(FileToolFixtures.retrieveResponse(MATERIAL_ID, "report.pdf", MaterialType.FILE, MaterialAccessType.GRAINED));
        when(materialAccessManager.accessList(MATERIAL_ID, 1)).thenReturn(accessListPage(1));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"materialId":"material-1","page":1}
                """);

        McpToolResult result = listFileAccessTool.call(context, arguments);

        @SuppressWarnings("unchecked")
        McpPageView<McpFileAccessView> page = (McpPageView<McpFileAccessView>) result.getStructuredContent();
        assertThat(page.getItems()).hasSize(1);
        McpFileAccessView access = page.getItems().getFirst();
        assertThat(access.getMaterialAccessId()).isEqualTo("access-1");
        assertThat(access.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(access.getAccountId()).isEqualTo("account-2");
        assertThat(access.getUsername()).isEqualTo("second.member");
        assertThat(context.getWorkspaceId()).isEqualTo(FileToolFixtures.WORKSPACE_ID);
    }

    private MaterialAccessPaginatedResponse accessListPage(int page) {
        PlainAccountProfileDto account = new PlainAccountProfileDto();
        account.setAccountId("account-2");
        account.setUsername("second.member");
        MaterialAccessDto access = new MaterialAccessDto();
        access.setMaterialAccessId("access-1");
        access.setMaterialId(MATERIAL_ID);
        access.setAccountId("account-2");
        access.setAccount(account);
        MaterialAccessPaginatedResponse response = new MaterialAccessPaginatedResponse();
        response.setMaterialAccessDtoPageDto(new PageDto<>(new PageImpl<>(List.of(access), PageRequest.of(page, 50), 51)));
        return response;
    }
}
