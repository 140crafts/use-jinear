package co.jinear.core.manager.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.response.material.MaterialRetrieveResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.material.MaterialAccessValidationService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MATERIAL_ID = "material-1";

    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private MaterialAccessValidationService materialAccessValidationService;

    private MaterialManager materialManager;

    @BeforeEach
    void setUp() {
        materialManager = new MaterialManager(
                materialRetrieveService,
                sessionInfoService,
                workspaceValidator,
                materialAccessValidationService
        );
    }

    @Test
    void should_retrieve_material_after_workspace_and_read_access_checks() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);

        MaterialRetrieveResponse response = materialManager.retrieve(MATERIAL_ID);

        assertThat(response.getMaterialDto()).isSameAs(materialDto);
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialReadAccess(ACCOUNT_ID, materialDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_is_not_in_material_workspace() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialManager.retrieve(MATERIAL_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(materialAccessValidationService);
    }

    @Test
    void should_throw_exception_when_account_cannot_read_material() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialReadAccess(ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialManager.retrieve(MATERIAL_ID))
                .isInstanceOf(NoAccessException.class);
    }

    private MaterialDto buildMaterial() {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        return materialDto;
    }
}
