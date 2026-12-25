package co.jinear.core.manager.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.material.MaterialAccessDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.material.MaterialAccessPaginatedResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.material.MaterialAccessService;
import co.jinear.core.service.material.MaterialAccessValidationService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialAccessManagerTest extends BaseTest {

    private static final String CURRENT_ACCOUNT_ID = "account-current";
    private static final String SESSION_ID = "session-current";
    private static final String TARGET_ACCOUNT_ID = "account-target";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MATERIAL_ID = "material-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final int PAGE = 2;

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private MaterialAccessValidationService materialAccessValidationService;
    @Mock
    private MaterialAccessService materialAccessService;
    @Mock
    private PassiveService passiveService;

    private MaterialAccessManager materialAccessManager;

    @BeforeEach
    void setUp() {
        materialAccessManager = new MaterialAccessManager(
                sessionInfoService,
                workspaceValidator,
                materialRetrieveService,
                materialAccessValidationService,
                materialAccessService,
                passiveService
        );
    }

    @Test
    void should_return_access_list_after_read_access_check() {
        MaterialDto materialDto = buildMaterial();
        MaterialAccessDto materialAccessDto = new MaterialAccessDto();
        Page<MaterialAccessDto> accessPage = new PageImpl<>(List.of(materialAccessDto));
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        when(materialAccessService.retrieveAccessList(MATERIAL_ID, PAGE)).thenReturn(accessPage);

        MaterialAccessPaginatedResponse response = materialAccessManager.accessList(MATERIAL_ID, PAGE);

        assertThat(response.getMaterialAccessDtoPageDto().getContent()).containsExactly(materialAccessDto);
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, materialAccessService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(CURRENT_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialReadAccess(CURRENT_ACCOUNT_ID, materialDto);
        inOrder.verify(materialAccessService).retrieveAccessList(MATERIAL_ID, PAGE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_return_access_list_when_account_cannot_read_material() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialReadAccess(CURRENT_ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialAccessManager.accessList(MATERIAL_ID, PAGE))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(materialAccessService);
    }

    @Test
    void should_give_access_after_change_access_check() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);

        BaseResponse response = materialAccessManager.giveAccess(MATERIAL_ID, TARGET_ACCOUNT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, materialAccessService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(CURRENT_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialChangeAccess(CURRENT_ACCOUNT_ID, materialDto);
        inOrder.verify(materialAccessValidationService).validateAccountIsMaterialWorkspaceMember(TARGET_ACCOUNT_ID, materialDto);
        inOrder.verify(materialAccessService).giveAccess(materialDto, TARGET_ACCOUNT_ID, CURRENT_ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_give_access_when_account_is_not_in_workspace() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(CURRENT_ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialAccessManager.giveAccess(MATERIAL_ID, TARGET_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(materialAccessValidationService, materialAccessService);
    }

    @Test
    void should_not_give_access_when_account_cannot_change_material() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialChangeAccess(CURRENT_ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialAccessManager.giveAccess(MATERIAL_ID, TARGET_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(materialAccessService);
    }

    @Test
    void should_not_give_access_to_an_account_outside_the_material_workspace() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new BusinessException("workspace.material.access-account-not-a-member")).when(materialAccessValidationService).validateAccountIsMaterialWorkspaceMember(TARGET_ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialAccessManager.giveAccess(MATERIAL_ID, TARGET_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.material.access-account-not-a-member");

        verifyNoInteractions(materialAccessService);
    }

    @Test
    void should_revoke_access_with_a_passive_of_current_account() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        when(passiveService.createUserActionPassive(CURRENT_ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = materialAccessManager.revokeAccess(MATERIAL_ID, TARGET_ACCOUNT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, passiveService, materialAccessService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(CURRENT_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialChangeAccess(CURRENT_ACCOUNT_ID, materialDto);
        inOrder.verify(materialAccessValidationService).validateAccountIsNotMaterialOwner(TARGET_ACCOUNT_ID, materialDto);
        inOrder.verify(passiveService).createUserActionPassive(CURRENT_ACCOUNT_ID);
        inOrder.verify(materialAccessService).revokeAccess(materialDto, TARGET_ACCOUNT_ID, PASSIVE_ID, CURRENT_ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_revoke_access_of_material_owner() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NotValidException()).when(materialAccessValidationService).validateAccountIsNotMaterialOwner(TARGET_ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialAccessManager.revokeAccess(MATERIAL_ID, TARGET_ACCOUNT_ID))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(passiveService, materialAccessService);
    }

    @Test
    void should_not_revoke_access_when_account_cannot_change_material() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(CURRENT_ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialChangeAccess(CURRENT_ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialAccessManager.revokeAccess(MATERIAL_ID, TARGET_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService, materialAccessService);
    }

    private MaterialDto buildMaterial() {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        return materialDto;
    }
}
