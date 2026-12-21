package co.jinear.core.service.material;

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
import co.jinear.core.model.vo.material.MaterialInitializeVo;
import co.jinear.core.model.vo.material.MaterialSearchVo;
import co.jinear.core.model.vo.media.InitializeWaitingMediaVo;
import co.jinear.core.repository.material.MaterialRepository;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.passive.PassiveService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static co.jinear.core.model.enumtype.material.MaterialAccessType.ANYONE_WITH_LINK;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialOperationService {

    private final MediaOperationService mediaOperationService;
    private final MaterialRepository materialRepository;
    private final MaterialEntityConverter materialEntityConverter;
    private final MaterialRetrieveService materialRetrieveService;
    private final MaterialSearchService materialSearchService;
    private final MaterialAccessService materialAccessService;
    private final PassiveService passiveService;
    private final MaterialFtsRefreshService materialFtsRefreshService;
    private final MaterialDtoConverter materialDtoConverter;
    private final MaterialActivityService materialActivityService;

    public void initialize(MaterialFolderInitializeVo materialFolderInitializeVo) {
        log.info("Initialize folder has started. materialFolderInitializeVo: {}", materialFolderInitializeVo);
        validateParentMaterialIsFolderAndWithinSameWorkspace(materialFolderInitializeVo);
        Material material = materialEntityConverter.convert(materialFolderInitializeVo);
        Material saved = materialRepository.save(material);
        giveOwnerAccessIfGrained(saved);
        materialFtsRefreshService.markDirty();
        MaterialDto materialDto = materialDtoConverter.convert(saved);
        materialActivityService.initializeMaterialFolderInitializedActivity(materialFolderInitializeVo.getOwnerId(), materialFolderInitializeVo.getOwnerSessionId(), materialDto);
    }

    public WaitingForUploadMaterialResultDto initialize(MaterialFileInitializeVo materialFileInitializeVo) {
        log.info("Initialize and retrieve file upload url has started. materialFileInitializeVo: {}", materialFileInitializeVo);
        validateParentMaterialIsFolderAndWithinSameWorkspace(materialFileInitializeVo);
        Material material = materialEntityConverter.convert(materialFileInitializeVo);
        Material saved = materialRepository.save(material);
        InitializeWaitingMediaVo initializeWaitingMediaVo = mapInitializeWaitingMediaVo(saved, materialFileInitializeVo);
        WaitingMediaResultDto waitingMediaResultDto = mediaOperationService.initializeWaitingMediaAndGetPresignedUploadUrl(initializeWaitingMediaVo);
        updateMediaId(saved, waitingMediaResultDto, material);
        giveOwnerAccessIfGrained(saved);
        materialFtsRefreshService.markDirty();
        return new WaitingForUploadMaterialResultDto(saved.getMaterialId(), waitingMediaResultDto);
    }

    public void notifyUploadComplete(String materialId, String performedBy, String performedBySessionId) {
        log.info("Notify upload complete has started. materialId: {}", materialId);
        Material material = materialRetrieveService.retrieveEntity(materialId);
        boolean uploadAlreadyCompleted = isUploadAlreadyCompleted(material);
        MaterialDto materialDto = materialDtoConverter.convert(material);
        mediaOperationService.updateAsUploadCompleted(material.getMediaId());
        if (!uploadAlreadyCompleted) {
            materialActivityService.initializeMaterialFileUploadCompletedActivity(performedBy, performedBySessionId, materialDto);
        }
    }

    public void moveTo(String materialId, String parentMaterialId, String performedBy, String performedBySessionId) {
        log.info("Move material has started. materialId: {}, parentMaterialId: {}", materialId, parentMaterialId);
        Material material = materialRetrieveService.retrieveEntity(materialId);
        if (Objects.nonNull(parentMaterialId)) {
            validateParentMaterialIsFolderInWorkspace(parentMaterialId, material.getWorkspaceId());
            validateParentMaterialIsNotTheMaterialOrInsideIt(materialId, parentMaterialId);
        }
        MaterialDto materialDtoBeforeMove = materialDtoConverter.convert(material);
        material.setParentMaterialId(parentMaterialId);
        materialRepository.save(material);
        materialActivityService.initializeMaterialParentMaterialChangedActivity(performedBy, performedBySessionId, materialDtoBeforeMove, parentMaterialId);
    }

    public void rename(String materialId, String newName, String performedBy, String performedBySessionId) {
        log.info("Rename material has started. materialId: {}, newName: {}", materialId, newName);
        Material material = materialRetrieveService.retrieveEntity(materialId);
        MaterialDto materialDtoBeforeRename = materialDtoConverter.convert(material);
        material.setName(newName);
        materialRepository.save(material);
        materialFtsRefreshService.markDirty();
        materialActivityService.initializeMaterialNameChangedActivity(performedBy, performedBySessionId, materialDtoBeforeRename, newName);
    }

    @Transactional
    public void delete(String materialId, String passiveId, String performedBy, String performedBySessionId) {
        log.info("Delete material has started. materialId: {}, passiveId: {}", materialId, passiveId);
        Optional<MaterialDto> materialDtoBeforeDelete = materialRetrieveService.retrieveEntityOptional(materialId).map(materialDtoConverter::convert);
        Deque<String> queue = new ArrayDeque<>();
        queue.add(materialId);
        while (!queue.isEmpty()) {
            String currentId = queue.poll();
            materialRetrieveService.retrieveEntityOptional(currentId)
                    .ifPresent(material -> {
                        material.setPassiveId(passiveId);
                        materialRepository.save(material);
                        if (MaterialType.FOLDER.equals(material.getMaterialType())) {
                            collectChildIds(material, queue);
                        }
                    });
        }
        materialFtsRefreshService.markDirty();
        materialDtoBeforeDelete.ifPresent(materialDto -> materialActivityService.initializeMaterialDeletedActivity(performedBy, performedBySessionId, materialDto));
    }

    @Transactional
    public void updateAccessType(String materialId, MaterialAccessType nextMaterialAccessType, String currentAccountId, String currentAccountSessionId) {
        log.info("Update access has started. materialId: {}, nextMaterialAccessType: {}", materialId, nextMaterialAccessType);
        Material material = materialRetrieveService.retrieveEntity(materialId);
        MaterialDto materialDtoBeforeUpdate = materialDtoConverter.convert(material);
        MaterialAccessType existingMaterialAccessType = material.getMaterialAccessType();
        compareCurrentAndNextAccessTypeAndRevokeAccess(materialId, nextMaterialAccessType, existingMaterialAccessType, currentAccountId);
        if (Objects.nonNull(material.getMediaId())) {
            compareCurrentAndNextAccessTypeAndRevokeMediaAccess(nextMaterialAccessType, existingMaterialAccessType, material);
        }
        material.setMaterialAccessType(nextMaterialAccessType);
        materialRepository.save(material);
        materialActivityService.initializeMaterialAccessTypeChangedActivity(currentAccountId, currentAccountSessionId, materialDtoBeforeUpdate, nextMaterialAccessType);
    }

    private boolean isUploadAlreadyCompleted(Material material) {
        return Optional.of(material)
                .map(Material::getMedia)
                .map(Media::getUploadStatus)
                .filter(MediaFileUploadStatusType.COMPLETED::equals)
                .isPresent();
    }

    private void giveOwnerAccessIfGrained(Material material) {
        materialAccessService.giveOwnerAccessIfGrained(material.getMaterialId(), material.getOwnerId(), material.getMaterialAccessType());
    }

    private void collectChildIds(Material parent, Deque<String> queue) {
        int page = 0;
        Page<MaterialDto> children;
        do {
            MaterialSearchVo searchVo = new MaterialSearchVo();
            searchVo.setPage(page);
            searchVo.setParentMaterialId(parent.getMaterialId());
            searchVo.setWorkspaceId(parent.getWorkspaceId());
            children = materialSearchService.search(searchVo);
            for (MaterialDto child : children.getContent()) {
                queue.add(child.getMaterialId());
            }
            page++;
        } while (children.hasNext());
    }

    private InitializeWaitingMediaVo mapInitializeWaitingMediaVo(Material saved, MaterialFileInitializeVo materialFileInitializeVo) {
        InitializeWaitingMediaVo initializeWaitingMediaVo = new InitializeWaitingMediaVo();
        initializeWaitingMediaVo.setOwnerId(saved.getOwnerId());
        initializeWaitingMediaVo.setRelatedObjectId(saved.getMaterialId());
        initializeWaitingMediaVo.setFileType(FileType.MATERIAL_MEDIA);
        initializeWaitingMediaVo.setMediaOwnerType(MediaOwnerType.MATERIAL);
        initializeWaitingMediaVo.setVisibility(MediaVisibilityType.PRIVATE);
        initializeWaitingMediaVo.setOriginalName(saved.getName());
        initializeWaitingMediaVo.setContentType(materialFileInitializeVo.getContentType());
        initializeWaitingMediaVo.setFileSize(materialFileInitializeVo.getFileSize());
        return initializeWaitingMediaVo;
    }

    private void updateMediaId(Material saved, WaitingMediaResultDto waitingMediaResultDto, Material material) {
        saved.setMediaId(waitingMediaResultDto.getMediaId());
        materialRepository.save(material);
    }

    private void validateParentMaterialIsFolderInWorkspace(String parentMaterialId, String workspaceId) {
        boolean isFolderInWorkspace = materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(parentMaterialId, MaterialType.FOLDER, workspaceId);
        if (!isFolderInWorkspace) {
            throw new NotFoundException();
        }
    }

    private void validateParentMaterialIsNotTheMaterialOrInsideIt(String materialId, String parentMaterialId) {
        if (materialRetrieveService.isMaterialOrInsideMaterial(parentMaterialId, materialId)) {
            throw new BusinessException("workspace.material.cannot-move-into-itself");
        }
    }

    private void validateParentMaterialIsFolderAndWithinSameWorkspace(MaterialInitializeVo materialInitializeVo) {
        String parentMaterialId = materialInitializeVo.getParentMaterialId();
        String workspaceId = materialInitializeVo.getWorkspaceId();
        if (Objects.nonNull(parentMaterialId)) {
            log.info("Validate parent material is folder and within same workspace has started. parentMaterialId: {}, workspaceId: {}", parentMaterialId, workspaceId);
            boolean isFolderAndSameWorkspace = materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull(parentMaterialId, MaterialType.FOLDER, workspaceId);
            if (!isFolderAndSameWorkspace) {
                throw new NotValidException();
            }
        }
    }

    private void compareCurrentAndNextAccessTypeAndRevokeAccess(String materialId, MaterialAccessType nextMaterialAccessType, MaterialAccessType existingMaterialAccessType, String currentAccountId) {
        if (!existingMaterialAccessType.equals(nextMaterialAccessType) && List.of(existingMaterialAccessType, nextMaterialAccessType).contains(MaterialAccessType.GRAINED)) {
            String userActionPassiveId = passiveService.createUserActionPassive(currentAccountId);
            log.info("Access type changed. Old or new access type is grained. Revoking every access. existingMaterialAccessType: {}, next: {}, userActionPassiveId: {}", nextMaterialAccessType, userActionPassiveId);
            materialAccessService.revokeEveryAccess(materialId, userActionPassiveId);
        }
    }

    private void compareCurrentAndNextAccessTypeAndRevokeMediaAccess(MaterialAccessType nextMaterialAccessType, MaterialAccessType existingMaterialAccessType, Material material) {
        if (ANYONE_WITH_LINK.equals(existingMaterialAccessType) && !ANYONE_WITH_LINK.equals(nextMaterialAccessType)) {
            mediaOperationService.updateMediaVisibility(material.getMediaId(), MediaVisibilityType.PRIVATE);
        } else if (ANYONE_WITH_LINK.equals(nextMaterialAccessType)) {
            mediaOperationService.updateMediaVisibility(material.getMediaId(), MediaVisibilityType.PUBLIC);
        }
    }
}
