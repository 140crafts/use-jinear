package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.material.MaterialListingManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.request.material.MaterialTextSearchRequest;
import co.jinear.core.model.response.material.MaterialPaginatedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SearchFilesToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private MaterialListingManager materialListingManager;

    private SearchFilesTool searchFilesTool;

    @BeforeEach
    void setUp() {
        searchFilesTool = new SearchFilesTool(materialListingManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_files_read_scope() {
        McpToolDefinition definition = searchFilesTool.definition();

        assertThat(definition.getName()).isEqualTo("search_files");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_search_files_of_the_workspace_with_query_and_type() {
        MaterialDto folder = new MaterialDto();
        folder.setMaterialId("folder-1");
        folder.setName("Contracts");
        folder.setMaterialType(MaterialType.FOLDER);
        MaterialPaginatedResponse response = new MaterialPaginatedResponse();
        response.setMaterialDtoPageDto(new PageDto<>(new PageImpl<>(List.of(folder))));
        when(materialListingManager.searchText(eq(WORKSPACE_ID), any(MaterialTextSearchRequest.class), eq(3))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","query":"contr","type":"FOLDER","page":3}
                """);

        McpToolResult result = searchFilesTool.call(context, arguments);

        ArgumentCaptor<MaterialTextSearchRequest> requestCaptor = ArgumentCaptor.forClass(MaterialTextSearchRequest.class);
        verify(materialListingManager).searchText(eq(WORKSPACE_ID), requestCaptor.capture(), eq(3));
        assertThat(requestCaptor.getValue().getQuery()).isEqualTo("contr");
        assertThat(requestCaptor.getValue().getMaterialType()).isEqualTo(MaterialType.FOLDER);
        McpPageView<McpFileView> view = (McpPageView<McpFileView>) result.getStructuredContent();
        assertThat(view.getItems()).extracting(McpFileView::getMaterialId, McpFileView::getMaterialType)
                .containsExactly(tuple("folder-1", "FOLDER"));
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_query_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        assertThatThrownBy(() -> searchFilesTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("query");
                });

        verifyNoInteractions(materialListingManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_type_is_unknown() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","query":"contr","type":"PICTURE"}
                """);

        assertThatThrownBy(() -> searchFilesTool.call(context, arguments))
                .isInstanceOf(McpToolException.class)
                .hasMessage("mcp.error.argument.unreadable");

        verifyNoInteractions(materialListingManager);
    }
}
