package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.material.MaterialListingManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.material.MaterialHierarchyDto;
import co.jinear.core.model.dto.material.PathAwareMaterialDto;
import co.jinear.core.model.enumtype.material.MaterialSearchSortType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import co.jinear.core.model.mcp.view.McpFileView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.request.material.MaterialSearchRequest;
import co.jinear.core.model.response.material.ParentMaterialDtoResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListFilesToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private MaterialListingManager materialListingManager;

    private ListFilesTool listFilesTool;

    @BeforeEach
    void setUp() {
        listFilesTool = new ListFilesTool(materialListingManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_files_read_scope() {
        McpToolDefinition definition = listFilesTool.definition();

        assertThat(definition.getName()).isEqualTo("list_files");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_pass_the_sort_argument_to_the_listing() {
        ParentMaterialDtoResponse response = response(null);
        when(materialListingManager.search(any(MaterialSearchRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","sort":"SIZE_DESC"}
                """);

        listFilesTool.call(context, arguments);

        ArgumentCaptor<MaterialSearchRequest> requestCaptor = ArgumentCaptor.forClass(MaterialSearchRequest.class);
        verify(materialListingManager).search(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getMaterialSearchSortType()).isEqualTo(MaterialSearchSortType.SIZE_DESC);
    }

    @Test
    void should_keep_newest_first_when_no_sort_is_given() {
        ParentMaterialDtoResponse response = response(null);
        when(materialListingManager.search(any(MaterialSearchRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        listFilesTool.call(context, arguments);

        ArgumentCaptor<MaterialSearchRequest> requestCaptor = ArgumentCaptor.forClass(MaterialSearchRequest.class);
        verify(materialListingManager).search(requestCaptor.capture());
        MaterialSearchRequest request = requestCaptor.getValue();
        assertThat(request.getMaterialSearchSortType()).isEqualTo(MaterialSearchSortType.IDATE_DESC);
        assertThat(request.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(request.getParentMaterialId()).isNull();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_publish_the_allowed_values_of_the_sort_argument() {
        McpSchemaNode sort = listFilesTool.definition().getInputSchema().getProperties().get("sort");

        assertThat(sort.getEnumValues()).containsExactly(
                "IDATE_DESC", "IDATE_ASC", "UDATE_DESC", "UDATE_ASC", "NAME_ASC", "NAME_DESC", "SIZE_ASC", "SIZE_DESC");
    }

    @Test
    void should_return_error_when_the_folder_id_is_a_file() {
        ParentMaterialDtoResponse response = response(MaterialType.FILE);
        when(materialListingManager.search(any(MaterialSearchRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","parentFolderId":"file-1"}
                """);

        McpToolResult result = listFilesTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.file.is-file");
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_contents_of_a_folder() {
        MaterialDto file = new MaterialDto();
        file.setMaterialId("file-2");
        file.setName("plan.pdf");
        file.setMaterialType(MaterialType.FILE);
        ParentMaterialDtoResponse response = response(MaterialType.FOLDER, file);
        when(materialListingManager.search(any(MaterialSearchRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","parentFolderId":"folder-1","type":"FILE","page":1}
                """);

        McpToolResult result = listFilesTool.call(context, arguments);

        ArgumentCaptor<MaterialSearchRequest> requestCaptor = ArgumentCaptor.forClass(MaterialSearchRequest.class);
        verify(materialListingManager).search(requestCaptor.capture());
        MaterialSearchRequest request = requestCaptor.getValue();
        assertThat(request.getParentMaterialId()).isEqualTo("folder-1");
        assertThat(request.getMaterialType()).isEqualTo(MaterialType.FILE);
        assertThat(request.getPage()).isEqualTo(1);
        McpPageView<McpFileView> view = (McpPageView<McpFileView>) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(view.getItems()).extracting(McpFileView::getMaterialId).containsExactly("file-2");
    }

    private ParentMaterialDtoResponse response(MaterialType containerType, MaterialDto... contents) {
        MaterialHierarchyDto hierarchy = new MaterialHierarchyDto();
        if (containerType != null) {
            PathAwareMaterialDto container = new PathAwareMaterialDto();
            container.setMaterialType(containerType);
            hierarchy.setContainer(container);
        }
        Page<MaterialDto> contentPage = new PageImpl<>(List.of(contents));
        hierarchy.setContent(new PageDto<>(contentPage));
        ParentMaterialDtoResponse response = new ParentMaterialDtoResponse();
        response.setMaterialHierarchyDto(hierarchy);
        return response;
    }
}
