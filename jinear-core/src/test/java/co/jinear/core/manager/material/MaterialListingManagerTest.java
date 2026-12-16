package co.jinear.core.manager.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.material.MaterialSearchRequestToVoConverter;
import co.jinear.core.converter.material.MaterialTextSearchRequestToVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.material.MaterialHierarchyDto;
import co.jinear.core.model.dto.material.PathAwareMaterialDto;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.request.material.MaterialSearchRequest;
import co.jinear.core.model.request.material.MaterialTextSearchRequest;
import co.jinear.core.model.response.material.MaterialPaginatedResponse;
import co.jinear.core.model.response.material.ParentMaterialDtoResponse;
import co.jinear.core.model.vo.material.MaterialFtsSearchVo;
import co.jinear.core.model.vo.material.MaterialSearchVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.material.MaterialAccessValidationService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.material.MaterialSearchService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialListingManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "acc";
    private static final String WORKSPACE_ID = "ws";
    private static final String PARENT_MATERIAL_ID = "folder-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private MaterialAccessValidationService materialAccessValidationService;
    @Mock
    private MaterialSearchService materialSearchService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private MaterialSearchRequestToVoConverter materialSearchRequestToVoConverter;
    @Mock
    private MaterialRetrieveService materialRetrieveService;

    private MaterialListingManager materialListingManager;

    @BeforeEach
    void setUp() {
        MaterialTextSearchRequestToVoConverter materialTextSearchRequestToVoConverter = Mappers.getMapper(MaterialTextSearchRequestToVoConverter.class);
        materialListingManager = new MaterialListingManager(
                sessionInfoService,
                materialAccessValidationService,
                materialSearchService,
                workspaceValidator,
                materialSearchRequestToVoConverter,
                materialRetrieveService,
                materialTextSearchRequestToVoConverter
        );
    }

    @Test
    void should_search_root_materials_without_perspective_for_workspace_admin() {
        MaterialSearchRequest request = buildSearchRequest(null);
        MaterialSearchVo materialSearchVo = new MaterialSearchVo();
        MaterialDto materialDto = new MaterialDto();
        Page<MaterialDto> searchResult = new PageImpl<>(List.of(materialDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(materialSearchRequestToVoConverter.convert(request, null)).thenReturn(materialSearchVo);
        when(materialSearchService.search(materialSearchVo)).thenReturn(searchResult);

        ParentMaterialDtoResponse response = materialListingManager.search(request);

        MaterialHierarchyDto materialHierarchyDto = response.getMaterialHierarchyDto();
        assertThat(materialHierarchyDto.getContent().getContent()).containsExactly(materialDto);
        assertThat(materialHierarchyDto.getContainer()).isNull();
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, materialSearchRequestToVoConverter, materialSearchService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialSearchRequestToVoConverter).convert(request, null);
        inOrder.verify(materialSearchService).search(materialSearchVo);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(materialAccessValidationService, materialRetrieveService);
    }

    @Test
    void should_search_folder_content_from_member_perspective_with_folder_path() {
        MaterialSearchRequest request = buildSearchRequest(PARENT_MATERIAL_ID);
        MaterialSearchVo materialSearchVo = new MaterialSearchVo();
        materialSearchVo.setParentMaterialId(PARENT_MATERIAL_ID);
        Page<MaterialDto> searchResult = new PageImpl<>(List.of());
        PathAwareMaterialDto container = new PathAwareMaterialDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);
        when(materialSearchRequestToVoConverter.convert(request, ACCOUNT_ID)).thenReturn(materialSearchVo);
        when(materialSearchService.search(materialSearchVo)).thenReturn(searchResult);
        when(materialRetrieveService.retrievePathAware(PARENT_MATERIAL_ID)).thenReturn(container);

        ParentMaterialDtoResponse response = materialListingManager.search(request);

        MaterialHierarchyDto materialHierarchyDto = response.getMaterialHierarchyDto();
        assertThat(materialHierarchyDto.getContainer()).isSameAs(container);
        assertThat(materialHierarchyDto.getContent().getContent()).isEmpty();
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, materialAccessValidationService, materialSearchRequestToVoConverter, materialSearchService, materialRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialIsInWorkspace(PARENT_MATERIAL_ID, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialSearchRequestToVoConverter).convert(request, ACCOUNT_ID);
        inOrder.verify(materialSearchService).search(materialSearchVo);
        inOrder.verify(materialRetrieveService).retrievePathAware(PARENT_MATERIAL_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_search_when_parent_folder_is_in_another_workspace() {
        MaterialSearchRequest request = buildSearchRequest(PARENT_MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialIsInWorkspace(PARENT_MATERIAL_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialListingManager.search(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(materialSearchRequestToVoConverter, materialSearchService, materialRetrieveService);
    }

    @Test
    void should_not_search_when_account_is_not_in_workspace() {
        MaterialSearchRequest request = buildSearchRequest(PARENT_MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialListingManager.search(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(materialAccessValidationService, materialSearchRequestToVoConverter, materialSearchService, materialRetrieveService);
    }

    @Test
    void should_pass_the_caller_and_the_workspace_admin_flag_to_text_search() {
        Page<MaterialDto> emptyPage = Page.empty();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(materialSearchService.searchText(any(MaterialFtsSearchVo.class))).thenReturn(emptyPage);
        MaterialTextSearchRequest request = new MaterialTextSearchRequest();
        request.setQuery("report");
        request.setMaterialType(MaterialType.FILE);

        MaterialPaginatedResponse response = materialListingManager.searchText(WORKSPACE_ID, request, 2);

        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        ArgumentCaptor<MaterialFtsSearchVo> captor = ArgumentCaptor.forClass(MaterialFtsSearchVo.class);
        verify(materialSearchService).searchText(captor.capture());
        MaterialFtsSearchVo materialFtsSearchVo = captor.getValue();
        assertThat(materialFtsSearchVo.getQuery()).isEqualTo("report");
        assertThat(materialFtsSearchVo.getMaterialType()).isEqualTo(MaterialType.FILE);
        assertThat(materialFtsSearchVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(materialFtsSearchVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(materialFtsSearchVo.isWorkspaceAdmin()).isTrue();
        assertThat(materialFtsSearchVo.getPage()).isEqualTo(2);
        assertThat(response.getMaterialDtoPageDto().getContent()).isEmpty();
    }

    @Test
    void should_not_search_text_when_account_is_not_in_workspace() {
        MaterialTextSearchRequest request = new MaterialTextSearchRequest();
        request.setQuery("report");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialListingManager.searchText(WORKSPACE_ID, request, 0))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(materialSearchService);
    }

    private MaterialSearchRequest buildSearchRequest(String parentMaterialId) {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setParentMaterialId(parentMaterialId);
        return request;
    }
}
