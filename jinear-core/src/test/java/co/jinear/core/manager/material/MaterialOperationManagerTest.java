package co.jinear.core.manager.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.material.MaterialInitializeFileUploadRequestToVoConverter;
import co.jinear.core.converter.material.MaterialInitializeFolderRequestToVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.material.WaitingForUploadMaterialResultDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.request.material.MaterialInitializeFileUploadRequest;
import co.jinear.core.model.request.material.MaterialInitializeFolderRequest;
import co.jinear.core.model.request.material.MaterialMoveRequest;
import co.jinear.core.model.request.material.MaterialRenameRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.material.MaterialInitializeFileUploadResponse;
import co.jinear.core.model.vo.material.MaterialFileInitializeVo;
import co.jinear.core.model.vo.material.MaterialFolderInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.material.MaterialAccessService;
import co.jinear.core.service.material.MaterialAccessValidationService;
import co.jinear.core.service.material.MaterialOperationService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.workspace.WorkspaceMediaLimitQueryService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialOperationManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String OWNER_ID = "owner";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MATERIAL_ID = "material-1";
    private static final String PARENT_MATERIAL_ID = "folder-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final Long FILE_SIZE = 2048L;
    private static final String MEDIA_ID = "media-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private MaterialOperationService materialOperationService;
    @Mock
    private MaterialAccessValidationService materialAccessValidationService;
    @Mock
    private MaterialAccessService materialAccessService;
    @Mock
    private MaterialInitializeFolderRequestToVoConverter materialInitializeFolderRequestToVoConverter;
    @Mock
    private MaterialInitializeFileUploadRequestToVoConverter materialInitializeFileUploadRequestToVoConverter;
    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private WorkspaceMediaLimitQueryService workspaceMediaLimitQueryService;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private MediaRetrieveService mediaRetrieveService;

    private MaterialOperationManager materialOperationManager;

    @BeforeEach
    void setUp() {
        materialOperationManager = new MaterialOperationManager(
                sessionInfoService,
                workspaceValidator,
                materialOperationService,
                materialAccessValidationService,
                materialAccessService,
                materialInitializeFolderRequestToVoConverter,
                materialInitializeFileUploadRequestToVoConverter,
                materialRetrieveService,
                passiveService,
                workspaceMediaLimitQueryService,
                workspaceTierValidator,
                mediaRetrieveService
        );
    }

    @Test
    void should_initialize_folder_after_workspace_and_tier_checks() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Invoices");
        request.setMaterialAccessType(MaterialAccessType.WORKSPACE_MEMBERS);
        MaterialFolderInitializeVo materialFolderInitializeVo = new MaterialFolderInitializeVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialInitializeFolderRequestToVoConverter.convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(materialFolderInitializeVo);

        BaseResponse response = materialOperationManager.initializeFolder(request, WORKSPACE_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, workspaceTierValidator, materialInitializeFolderRequestToVoConverter, materialOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceTierValidator).validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.WORKSPACE_MEMBERS);
        inOrder.verify(materialInitializeFolderRequestToVoConverter).convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(materialOperationService).initialize(materialFolderInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_initialize_folder_shared_with_link_when_tier_does_not_allow_it() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setMaterialAccessType(MaterialAccessType.ANYONE_WITH_LINK);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new BusinessException()).when(workspaceTierValidator).validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.ANYONE_WITH_LINK);

        assertThatThrownBy(() -> materialOperationManager.initializeFolder(request, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(materialInitializeFolderRequestToVoConverter, materialOperationService);
    }

    @Test
    void should_not_initialize_folder_when_account_is_not_in_workspace() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialOperationManager.initializeFolder(request, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceTierValidator, materialOperationService);
    }

    @Test
    void should_move_material_after_change_access_check() {
        MaterialDto materialDto = buildMaterial();
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(MATERIAL_ID);
        request.setParentMaterialId(PARENT_MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);

        BaseResponse response = materialOperationManager.moveTo(request);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, materialOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialChangeAccess(ACCOUNT_ID, materialDto);
        inOrder.verify(materialAccessValidationService).validateMaterialReadAccess(ACCOUNT_ID, PARENT_MATERIAL_ID);
        inOrder.verify(materialOperationService).moveTo(MATERIAL_ID, PARENT_MATERIAL_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_move_material_to_root_without_a_target_folder_read_check() {
        MaterialDto materialDto = buildMaterial();
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);

        materialOperationManager.moveTo(request);

        verify(materialAccessValidationService, never()).validateMaterialReadAccess(any(String.class), any(String.class));
        verify(materialOperationService).moveTo(MATERIAL_ID, null, ACCOUNT_ID, SESSION_ID);
    }

    @Test
    void should_not_move_material_into_a_folder_the_account_cannot_see() {
        MaterialDto materialDto = buildMaterial();
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(MATERIAL_ID);
        request.setParentMaterialId(PARENT_MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialReadAccess(ACCOUNT_ID, PARENT_MATERIAL_ID);

        assertThatThrownBy(() -> materialOperationManager.moveTo(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(materialOperationService);
    }

    @Test
    void should_not_move_material_when_account_cannot_change_it() {
        MaterialDto materialDto = buildMaterial();
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialChangeAccess(ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialOperationManager.moveTo(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(materialOperationService);
    }

    @Test
    void should_rename_material_after_change_access_check() {
        MaterialDto materialDto = buildMaterial();
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(MATERIAL_ID);
        request.setNewName("Contracts");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);

        BaseResponse response = materialOperationManager.rename(request);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, materialOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialChangeAccess(ACCOUNT_ID, materialDto);
        inOrder.verify(materialOperationService).rename(MATERIAL_ID, "Contracts", ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_rename_material_when_account_is_not_in_workspace() {
        MaterialDto materialDto = buildMaterial();
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialOperationManager.rename(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(materialAccessValidationService, materialOperationService);
    }

    @Test
    void should_initialize_file_upload_in_a_folder_after_tier_limit_and_parent_access_checks() {
        MaterialInitializeFileUploadRequest request = buildUploadRequest(PARENT_MATERIAL_ID);
        MaterialFileInitializeVo materialFileInitializeVo = new MaterialFileInitializeVo();
        WaitingForUploadMaterialResultDto waitingForUploadMaterialResultDto = new WaitingForUploadMaterialResultDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialInitializeFileUploadRequestToVoConverter.convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(materialFileInitializeVo);
        when(materialOperationService.initialize(materialFileInitializeVo)).thenReturn(waitingForUploadMaterialResultDto);

        MaterialInitializeFileUploadResponse response = materialOperationManager.initializeFileUpload(request, WORKSPACE_ID);

        assertThat(response.getWaitingForUploadMaterialResultDto()).isSameAs(waitingForUploadMaterialResultDto);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, workspaceTierValidator, workspaceMediaLimitQueryService, materialAccessValidationService, materialInitializeFileUploadRequestToVoConverter, materialOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceTierValidator).validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.OWNER_ONLY);
        inOrder.verify(workspaceMediaLimitQueryService).validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, FILE_SIZE);
        inOrder.verify(materialAccessValidationService).validateMaterialReadAccess(ACCOUNT_ID, PARENT_MATERIAL_ID);
        inOrder.verify(materialInitializeFileUploadRequestToVoConverter).convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(materialOperationService).initialize(materialFileInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_initialize_file_upload_at_root_without_parent_access_check() {
        MaterialInitializeFileUploadRequest request = buildUploadRequest(null);
        MaterialFileInitializeVo materialFileInitializeVo = new MaterialFileInitializeVo();
        WaitingForUploadMaterialResultDto waitingForUploadMaterialResultDto = new WaitingForUploadMaterialResultDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialInitializeFileUploadRequestToVoConverter.convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(materialFileInitializeVo);
        when(materialOperationService.initialize(materialFileInitializeVo)).thenReturn(waitingForUploadMaterialResultDto);

        MaterialInitializeFileUploadResponse response = materialOperationManager.initializeFileUpload(request, WORKSPACE_ID);

        assertThat(response.getWaitingForUploadMaterialResultDto()).isSameAs(waitingForUploadMaterialResultDto);
        verifyNoInteractions(materialAccessValidationService);
    }

    @Test
    void should_not_initialize_file_upload_when_storage_limit_is_exceeded() {
        MaterialInitializeFileUploadRequest request = buildUploadRequest(PARENT_MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new BusinessException("workspace.max-file-size-reached")).when(workspaceMediaLimitQueryService).validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, FILE_SIZE);

        assertThatThrownBy(() -> materialOperationManager.initializeFileUpload(request, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.max-file-size-reached");

        verifyNoInteractions(materialAccessValidationService, materialInitializeFileUploadRequestToVoConverter, materialOperationService);
    }

    @Test
    void should_not_initialize_file_upload_when_account_cannot_read_parent_folder() {
        MaterialInitializeFileUploadRequest request = buildUploadRequest(PARENT_MATERIAL_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialReadAccess(ACCOUNT_ID, PARENT_MATERIAL_ID);

        assertThatThrownBy(() -> materialOperationManager.initializeFileUpload(request, WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(materialInitializeFileUploadRequestToVoConverter, materialOperationService);
    }

    @Test
    void should_not_initialize_file_upload_shared_with_link_when_tier_does_not_allow_it() {
        MaterialInitializeFileUploadRequest request = buildUploadRequest(null);
        request.setMaterialAccessType(MaterialAccessType.ANYONE_WITH_LINK);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new BusinessException()).when(workspaceTierValidator).validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.ANYONE_WITH_LINK);

        assertThatThrownBy(() -> materialOperationManager.initializeFileUpload(request, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceMediaLimitQueryService, materialOperationService);
    }

    @Test
    void should_notify_upload_complete_after_ownership_and_storage_checks() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(buildFileWithMedia());
        when(mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).thenReturn(true);

        BaseResponse response = materialOperationManager.notifyFileUploadComplete(WORKSPACE_ID, MATERIAL_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, materialAccessValidationService, mediaRetrieveService, materialOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateOwnership(WORKSPACE_ID, MATERIAL_ID, ACCOUNT_ID);
        inOrder.verify(mediaRetrieveService).checkMediaFileExistsInStorage(MEDIA_ID);
        inOrder.verify(materialOperationService).notifyUploadComplete(MATERIAL_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_complete_file_upload_and_return_the_file_read_after_completion() {
        MaterialDto waitingFile = buildFileWithMedia();
        MaterialDto completedFile = buildFileWithMedia();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(waitingFile, completedFile);
        when(mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).thenReturn(true);

        MaterialDto result = materialOperationManager.completeFileUpload(WORKSPACE_ID, MATERIAL_ID);

        assertThat(result).isSameAs(completedFile);
        InOrder inOrder = inOrder(materialOperationService, materialRetrieveService);
        inOrder.verify(materialOperationService).notifyUploadComplete(MATERIAL_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
    }

    @Test
    void should_not_complete_file_upload_when_the_file_is_not_in_storage() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(buildFileWithMedia());
        when(mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialOperationManager.completeFileUpload(WORKSPACE_ID, MATERIAL_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("media.upload.file-not-in-storage");

        verifyNoInteractions(materialOperationService);
    }

    @Test
    void should_not_complete_file_upload_for_a_folder() {
        MaterialDto folder = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(folder);

        assertThatThrownBy(() -> materialOperationManager.completeFileUpload(WORKSPACE_ID, MATERIAL_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("media.upload.file-not-in-storage");

        verifyNoInteractions(mediaRetrieveService, materialOperationService);
    }

    @Test
    void should_not_notify_upload_complete_when_account_is_not_the_file_owner() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateOwnership(WORKSPACE_ID, MATERIAL_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> materialOperationManager.notifyFileUploadComplete(WORKSPACE_ID, MATERIAL_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(mediaRetrieveService, materialOperationService);
    }

    @Test
    void should_delete_material_with_a_passive_of_current_account() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = materialOperationManager.deletePermanent(MATERIAL_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, passiveService, materialOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialChangeAccess(ACCOUNT_ID, materialDto);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(materialOperationService).delete(MATERIAL_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_delete_material_when_account_cannot_change_it() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialChangeAccess(ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialOperationManager.deletePermanent(MATERIAL_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService, materialOperationService);
    }

    @Test
    void should_update_access_type_and_give_owner_access_after_checks() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);

        BaseResponse response = materialOperationManager.updateAccessType(MATERIAL_ID, MaterialAccessType.WORKSPACE_MEMBERS);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, workspaceTierValidator, materialOperationService, materialAccessService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(materialRetrieveService).retrieve(MATERIAL_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialChangeAccess(ACCOUNT_ID, materialDto);
        inOrder.verify(workspaceTierValidator).validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.WORKSPACE_MEMBERS);
        inOrder.verify(materialOperationService).updateAccessType(MATERIAL_ID, MaterialAccessType.WORKSPACE_MEMBERS, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(materialAccessService).giveOwnerAccessIfGrained(MATERIAL_ID, OWNER_ID, MaterialAccessType.WORKSPACE_MEMBERS);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_give_the_owner_access_when_an_admin_switches_material_to_grained() {
        MaterialDto materialDto = buildMaterial();
        materialDto.setMaterialAccessType(MaterialAccessType.OWNER_ONLY);
        when(sessionInfoService.currentAccountId()).thenReturn("admin");
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);

        materialOperationManager.updateAccessType(MATERIAL_ID, MaterialAccessType.GRAINED);

        verify(materialAccessService).giveOwnerAccessIfGrained(MATERIAL_ID, OWNER_ID, MaterialAccessType.GRAINED);
    }

    @Test
    void should_not_update_access_type_to_link_sharing_when_tier_does_not_allow_it() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new BusinessException()).when(workspaceTierValidator).validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.ANYONE_WITH_LINK);

        assertThatThrownBy(() -> materialOperationManager.updateAccessType(MATERIAL_ID, MaterialAccessType.ANYONE_WITH_LINK))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(materialOperationService, materialAccessService);
    }

    @Test
    void should_not_update_access_type_when_account_cannot_change_material() {
        MaterialDto materialDto = buildMaterial();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialChangeAccess(ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialOperationManager.updateAccessType(MATERIAL_ID, MaterialAccessType.GRAINED))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceTierValidator, materialOperationService, materialAccessService);
    }

    private MaterialDto buildMaterial() {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        materialDto.setOwnerId(OWNER_ID);
        return materialDto;
    }

    private MaterialDto buildFileWithMedia() {
        MaterialDto materialDto = buildMaterial();
        materialDto.setMediaId(MEDIA_ID);
        return materialDto;
    }

    private MaterialInitializeFileUploadRequest buildUploadRequest(String parentMaterialId) {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("report.pdf");
        request.setParentMaterialId(parentMaterialId);
        request.setFileSize(FILE_SIZE);
        return request;
    }
}
