package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.material.MaterialDtoConverter;
import co.jinear.core.converter.material.MaterialEntityConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.material.WaitingForUploadMaterialResultDto;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.material.MaterialFileInitializeVo;
import co.jinear.core.model.vo.material.MaterialFolderInitializeVo;
import co.jinear.core.model.vo.material.MaterialSearchVo;
import co.jinear.core.model.vo.media.InitializeWaitingMediaVo;
import co.jinear.core.repository.material.MaterialRepository;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class MaterialOperationServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String OWNER_ACCOUNT_ID = "owner";
    private static final String MATERIAL_ID = "material-1";
    private static final String PARENT_MATERIAL_ID = "parent-1";
    private static final String MEDIA_ID = "media-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private MaterialRepository materialRepository;
    @Mock
    private MaterialEntityConverter materialEntityConverter;
    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private MaterialSearchService materialSearchService;
    @Mock
    private MaterialAccessService materialAccessService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private MaterialFtsRefreshService materialFtsRefreshService;
    @Mock
    private MaterialDtoConverter materialDtoConverter;
    @Mock
    private MaterialActivityService materialActivityService;

    private MaterialOperationService materialOperationService;

    @BeforeEach
    void setUp() {
        materialOperationService = new MaterialOperationService(
                mediaOperationService,
                materialRepository,
                materialEntityConverter,
                materialRetrieveService,
                materialSearchService,
                materialAccessService,
                passiveService,
                materialFtsRefreshService,
                materialDtoConverter,
                materialActivityService
        );
    }

    @Test
    void should_save_folder_at_root_give_owner_access_mark_fts_dirty_and_initialize_its_activity() {
        MaterialFolderInitializeVo folderVo = buildFolderVo(null);
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FOLDER, MaterialAccessType.GRAINED);
        MaterialDto materialDto = buildMaterialDto(MATERIAL_ID);
        when(materialEntityConverter.convert(folderVo)).thenReturn(material);
        when(materialRepository.save(material)).thenReturn(material);
        when(materialDtoConverter.convert(material)).thenReturn(materialDto);

        materialOperationService.initialize(folderVo);

        verify(materialRepository, never()).existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(any(), any(), any());
        verify(materialAccessService).giveOwnerAccessIfGrained(MATERIAL_ID, OWNER_ACCOUNT_ID, MaterialAccessType.GRAINED);
        verify(materialFtsRefreshService).markDirty();
        verify(materialActivityService).initializeMaterialFolderInitializedActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDto);
    }

    @Test
    void should_save_folder_into_a_parent_folder_of_the_same_workspace() {
        MaterialFolderInitializeVo folderVo = buildFolderVo(PARENT_MATERIAL_ID);
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FOLDER, MaterialAccessType.WORKSPACE_MEMBERS);
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(PARENT_MATERIAL_ID, MaterialType.FOLDER, WORKSPACE_ID)).thenReturn(true);
        when(materialEntityConverter.convert(folderVo)).thenReturn(material);
        when(materialRepository.save(material)).thenReturn(material);

        materialOperationService.initialize(folderVo);

        verify(materialRepository).save(material);
    }

    @Test
    void should_throw_exception_when_folder_parent_is_not_a_folder_of_the_workspace() {
        MaterialFolderInitializeVo folderVo = buildFolderVo(PARENT_MATERIAL_ID);
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(PARENT_MATERIAL_ID, MaterialType.FOLDER, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialOperationService.initialize(folderVo))
                .isInstanceOf(NotValidException.class);

        verify(materialRepository, never()).save(any(Material.class));
        verifyNoInteractions(materialFtsRefreshService, materialAccessService, materialActivityService);
    }

    @Test
    void should_save_file_and_attach_waiting_media_with_presigned_upload_url() {
        MaterialFileInitializeVo fileVo = buildFileVo(null);
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        WaitingMediaResultDto waitingMediaResultDto = WaitingMediaResultDto.builder().mediaId(MEDIA_ID).presignedUrl("https://upload.example/file").build();
        when(materialEntityConverter.convert(fileVo)).thenReturn(material);
        when(materialRepository.save(material)).thenReturn(material);
        when(mediaOperationService.initializeWaitingMediaAndGetPresignedUploadUrl(any(InitializeWaitingMediaVo.class))).thenReturn(waitingMediaResultDto);

        WaitingForUploadMaterialResultDto result = materialOperationService.initialize(fileVo);

        ArgumentCaptor<InitializeWaitingMediaVo> captor = ArgumentCaptor.forClass(InitializeWaitingMediaVo.class);
        verify(mediaOperationService).initializeWaitingMediaAndGetPresignedUploadUrl(captor.capture());
        InitializeWaitingMediaVo mediaVo = captor.getValue();
        assertThat(mediaVo.getOwnerId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(mediaVo.getRelatedObjectId()).isEqualTo(MATERIAL_ID);
        assertThat(mediaVo.getFileType()).isEqualTo(FileType.MATERIAL_MEDIA);
        assertThat(mediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.MATERIAL);
        assertThat(mediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
        assertThat(mediaVo.getOriginalName()).isEqualTo("report.pdf");
        assertThat(mediaVo.getContentType()).isEqualTo("application/pdf");
        assertThat(mediaVo.getFileSize()).isEqualTo(2048L);
        assertThat(material.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(result.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(result.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(result.getPresignedUrl()).isEqualTo("https://upload.example/file");
        verify(materialRepository, times(2)).save(material);
        verify(materialFtsRefreshService).markDirty();
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_throw_exception_when_file_parent_is_not_a_folder_of_the_workspace() {
        MaterialFileInitializeVo fileVo = buildFileVo(PARENT_MATERIAL_ID);
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(PARENT_MATERIAL_ID, MaterialType.FOLDER, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialOperationService.initialize(fileVo))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(mediaOperationService, materialFtsRefreshService);
    }

    @Test
    void should_mark_media_as_upload_completed_and_initialize_file_upload_completed_activity() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        material.setMediaId(MEDIA_ID);
        Media media = new Media();
        media.setUploadStatus(MediaFileUploadStatusType.WAITING);
        material.setMedia(media);
        MaterialDto materialDto = buildMaterialDto(MATERIAL_ID);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);
        when(materialDtoConverter.convert(material)).thenReturn(materialDto);

        materialOperationService.notifyUploadComplete(MATERIAL_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(mediaOperationService).updateAsUploadCompleted(MEDIA_ID);
        verify(materialActivityService).initializeMaterialFileUploadCompletedActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDto);
    }

    @Test
    void should_not_initialize_file_upload_completed_activity_when_upload_is_already_completed() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        material.setMediaId(MEDIA_ID);
        Media media = new Media();
        media.setUploadStatus(MediaFileUploadStatusType.COMPLETED);
        material.setMedia(media);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);

        materialOperationService.notifyUploadComplete(MATERIAL_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(mediaOperationService).updateAsUploadCompleted(MEDIA_ID);
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_move_material_into_a_folder_of_the_same_workspace() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        MaterialDto materialDtoBeforeMove = buildMaterialDto(MATERIAL_ID);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(PARENT_MATERIAL_ID, MaterialType.FOLDER, WORKSPACE_ID)).thenReturn(true);
        when(materialRetrieveService.isMaterialOrInsideMaterial(PARENT_MATERIAL_ID, MATERIAL_ID)).thenReturn(false);
        when(materialDtoConverter.convert(material)).thenReturn(materialDtoBeforeMove);

        materialOperationService.moveTo(MATERIAL_ID, PARENT_MATERIAL_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        assertThat(material.getParentMaterialId()).isEqualTo(PARENT_MATERIAL_ID);
        verify(materialRepository).save(material);
        verify(materialActivityService).initializeMaterialParentMaterialChangedActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDtoBeforeMove, PARENT_MATERIAL_ID);
    }

    @Test
    void should_move_material_to_root_without_parent_validation() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        material.setParentMaterialId(PARENT_MATERIAL_ID);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);

        materialOperationService.moveTo(MATERIAL_ID, null, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(materialRepository, never()).existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(any(), any(), any());
        verify(materialRetrieveService, never()).isMaterialOrInsideMaterial(any(), any());
        assertThat(material.getParentMaterialId()).isNull();
        verify(materialRepository).save(material);
    }

    @Test
    void should_not_move_material_when_target_is_not_a_folder_of_the_same_workspace() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(PARENT_MATERIAL_ID, MaterialType.FOLDER, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialOperationService.moveTo(MATERIAL_ID, PARENT_MATERIAL_ID, OWNER_ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(NotFoundException.class);

        verify(materialRepository, never()).save(any(Material.class));
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_not_move_a_folder_into_itself() {
        Material folder = buildMaterial(MATERIAL_ID, MaterialType.FOLDER, MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(folder);
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(MATERIAL_ID, MaterialType.FOLDER, WORKSPACE_ID)).thenReturn(true);
        when(materialRetrieveService.isMaterialOrInsideMaterial(MATERIAL_ID, MATERIAL_ID)).thenReturn(true);

        assertThatThrownBy(() -> materialOperationService.moveTo(MATERIAL_ID, MATERIAL_ID, OWNER_ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.material.cannot-move-into-itself");

        verify(materialRepository, never()).save(any(Material.class));
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_not_move_a_folder_into_a_folder_inside_it() {
        Material folder = buildMaterial(MATERIAL_ID, MaterialType.FOLDER, MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(folder);
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull("grand-child-folder", MaterialType.FOLDER, WORKSPACE_ID)).thenReturn(true);
        when(materialRetrieveService.isMaterialOrInsideMaterial("grand-child-folder", MATERIAL_ID)).thenReturn(true);

        assertThatThrownBy(() -> materialOperationService.moveTo(MATERIAL_ID, "grand-child-folder", OWNER_ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.material.cannot-move-into-itself");

        assertThat(folder.getParentMaterialId()).isNull();
        verify(materialRepository, never()).save(any(Material.class));
    }

    @Test
    void should_rename_material_and_mark_fts_dirty() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        MaterialDto materialDtoBeforeRename = buildMaterialDto(MATERIAL_ID);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);
        when(materialDtoConverter.convert(material)).thenReturn(materialDtoBeforeRename);

        materialOperationService.rename(MATERIAL_ID, "renamed.pdf", OWNER_ACCOUNT_ID, SESSION_ID);

        assertThat(material.getName()).isEqualTo("renamed.pdf");
        verify(materialRepository).save(material);
        verify(materialFtsRefreshService).markDirty();
        verify(materialActivityService).initializeMaterialNameChangedActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDtoBeforeRename, "renamed.pdf");
    }

    @Test
    void should_soft_delete_a_file_with_the_passive_id() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        MaterialDto materialDtoBeforeDelete = buildMaterialDto(MATERIAL_ID);
        when(materialRetrieveService.retrieveEntityOptional(MATERIAL_ID)).thenReturn(Optional.of(material));
        when(materialDtoConverter.convert(material)).thenReturn(materialDtoBeforeDelete);

        materialOperationService.delete(MATERIAL_ID, PASSIVE_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        assertThat(material.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(materialRepository).save(material);
        verifyNoInteractions(materialSearchService);
        verify(materialFtsRefreshService).markDirty();
        verify(materialActivityService).initializeMaterialDeletedActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDtoBeforeDelete);
    }

    @Test
    void should_soft_delete_a_folder_with_every_descendant_across_pages() {
        Material folder = buildMaterial(MATERIAL_ID, MaterialType.FOLDER, MaterialAccessType.OWNER_ONLY);
        Material childFolder = buildMaterial("child-folder", MaterialType.FOLDER, MaterialAccessType.OWNER_ONLY);
        Material childFile = buildMaterial("child-file", MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        Material grandChildFile = buildMaterial("grand-child-file", MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieveEntityOptional(MATERIAL_ID)).thenReturn(Optional.of(folder));
        when(materialRetrieveService.retrieveEntityOptional("child-folder")).thenReturn(Optional.of(childFolder));
        when(materialRetrieveService.retrieveEntityOptional("child-file")).thenReturn(Optional.of(childFile));
        when(materialRetrieveService.retrieveEntityOptional("grand-child-file")).thenReturn(Optional.of(grandChildFile));
        PageImpl<MaterialDto> firstPage = new PageImpl<>(List.of(buildMaterialDto("child-folder")), PageRequest.of(0, 1), 2);
        PageImpl<MaterialDto> secondPage = new PageImpl<>(List.of(buildMaterialDto("child-file")), PageRequest.of(1, 1), 2);
        PageImpl<MaterialDto> grandChildPage = new PageImpl<>(List.of(buildMaterialDto("grand-child-file")));
        MaterialDto folderDtoBeforeDelete = buildMaterialDto(MATERIAL_ID);
        when(materialDtoConverter.convert(folder)).thenReturn(folderDtoBeforeDelete);
        when(materialSearchService.search(any(MaterialSearchVo.class))).thenReturn(firstPage, secondPage, grandChildPage);

        materialOperationService.delete(MATERIAL_ID, PASSIVE_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        assertThat(folder.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(childFolder.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(childFile.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(grandChildFile.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(materialFtsRefreshService).markDirty();
        verify(materialActivityService).initializeMaterialDeletedActivity(OWNER_ACCOUNT_ID, SESSION_ID, folderDtoBeforeDelete);
        verifyNoMoreInteractions(materialActivityService);
    }

    @Test
    void should_skip_a_material_that_is_already_deleted() {
        when(materialRetrieveService.retrieveEntityOptional(MATERIAL_ID)).thenReturn(Optional.empty());

        materialOperationService.delete(MATERIAL_ID, PASSIVE_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(materialRepository, never()).save(any(Material.class));
        verify(materialFtsRefreshService).markDirty();
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_revoke_every_access_and_initialize_access_type_changed_activity_when_access_type_changes_from_grained() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.GRAINED);
        MaterialDto materialDtoBeforeUpdate = buildMaterialDto(MATERIAL_ID);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);
        when(materialDtoConverter.convert(material)).thenReturn(materialDtoBeforeUpdate);
        when(passiveService.createUserActionPassive(OWNER_ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        materialOperationService.updateAccessType(MATERIAL_ID, MaterialAccessType.WORKSPACE_MEMBERS, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(materialAccessService).revokeEveryAccess(MATERIAL_ID, PASSIVE_ID);
        assertThat(material.getMaterialAccessType()).isEqualTo(MaterialAccessType.WORKSPACE_MEMBERS);
        verify(materialRepository).save(material);
        verify(materialActivityService).initializeMaterialAccessTypeChangedActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDtoBeforeUpdate, MaterialAccessType.WORKSPACE_MEMBERS);
    }

    @Test
    void should_revoke_every_access_when_access_type_changes_to_grained() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);
        when(passiveService.createUserActionPassive(OWNER_ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        materialOperationService.updateAccessType(MATERIAL_ID, MaterialAccessType.GRAINED, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(materialAccessService).revokeEveryAccess(MATERIAL_ID, PASSIVE_ID);
        assertThat(material.getMaterialAccessType()).isEqualTo(MaterialAccessType.GRAINED);
    }

    @Test
    void should_not_revoke_access_when_access_type_stays_grained() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.GRAINED);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);

        materialOperationService.updateAccessType(MATERIAL_ID, MaterialAccessType.GRAINED, OWNER_ACCOUNT_ID, SESSION_ID);

        verifyNoInteractions(materialAccessService, passiveService);
    }

    @Test
    void should_not_revoke_access_when_neither_access_type_is_grained() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);

        materialOperationService.updateAccessType(MATERIAL_ID, MaterialAccessType.WORKSPACE_MEMBERS, OWNER_ACCOUNT_ID, SESSION_ID);

        verifyNoInteractions(materialAccessService, passiveService, mediaOperationService);
    }

    @Test
    void should_make_media_public_when_access_type_changes_to_anyone_with_link() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.OWNER_ONLY);
        material.setMediaId(MEDIA_ID);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);

        materialOperationService.updateAccessType(MATERIAL_ID, MaterialAccessType.ANYONE_WITH_LINK, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(mediaOperationService).updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PUBLIC);
    }

    @Test
    void should_make_media_private_when_access_type_changes_from_anyone_with_link() {
        Material material = buildMaterial(MATERIAL_ID, MaterialType.FILE, MaterialAccessType.ANYONE_WITH_LINK);
        material.setMediaId(MEDIA_ID);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(material);

        materialOperationService.updateAccessType(MATERIAL_ID, MaterialAccessType.WORKSPACE_MEMBERS, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(mediaOperationService).updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PRIVATE);
    }

    @Test
    void should_change_the_access_type_of_a_folder_to_anyone_with_link_without_a_media_update() {
        Material folder = buildMaterial(MATERIAL_ID, MaterialType.FOLDER, MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieveEntity(MATERIAL_ID)).thenReturn(folder);

        materialOperationService.updateAccessType(MATERIAL_ID, MaterialAccessType.ANYONE_WITH_LINK, OWNER_ACCOUNT_ID, SESSION_ID);

        assertThat(folder.getMaterialAccessType()).isEqualTo(MaterialAccessType.ANYONE_WITH_LINK);
        verify(materialRepository).save(folder);
        verifyNoInteractions(mediaOperationService);
    }

    private MaterialFolderInitializeVo buildFolderVo(String parentMaterialId) {
        MaterialFolderInitializeVo folderVo = new MaterialFolderInitializeVo();
        folderVo.setWorkspaceId(WORKSPACE_ID);
        folderVo.setOwnerId(OWNER_ACCOUNT_ID);
        folderVo.setOwnerSessionId(SESSION_ID);
        folderVo.setParentMaterialId(parentMaterialId);
        folderVo.setName("Designs");
        folderVo.setMaterialAccessType(MaterialAccessType.GRAINED);
        return folderVo;
    }

    private MaterialFileInitializeVo buildFileVo(String parentMaterialId) {
        MaterialFileInitializeVo fileVo = new MaterialFileInitializeVo();
        fileVo.setWorkspaceId(WORKSPACE_ID);
        fileVo.setOwnerId(OWNER_ACCOUNT_ID);
        fileVo.setOwnerSessionId(SESSION_ID);
        fileVo.setParentMaterialId(parentMaterialId);
        fileVo.setName("report.pdf");
        fileVo.setContentType("application/pdf");
        fileVo.setFileSize(2048L);
        fileVo.setMaterialAccessType(MaterialAccessType.OWNER_ONLY);
        return fileVo;
    }

    private Material buildMaterial(String materialId, MaterialType materialType, MaterialAccessType accessType) {
        Material material = new Material();
        material.setMaterialId(materialId);
        material.setWorkspaceId(WORKSPACE_ID);
        material.setOwnerId(OWNER_ACCOUNT_ID);
        material.setName("report.pdf");
        material.setMaterialType(materialType);
        material.setMaterialAccessType(accessType);
        return material;
    }

    private MaterialDto buildMaterialDto(String materialId) {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(materialId);
        return materialDto;
    }
}
