package co.jinear.core.service.material;

import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeMaterialFolderInitializedActivity(String performedBy, String performedBySessionId, MaterialDto materialDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDto);
        vo.setType(WorkspaceActivityType.MATERIAL_FOLDER_INITIALIZED);
        vo.setNewState(materialDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeMaterialFileUploadCompletedActivity(String performedBy, String performedBySessionId, MaterialDto materialDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDto);
        vo.setType(WorkspaceActivityType.MATERIAL_FILE_UPLOAD_COMPLETED);
        vo.setNewState(materialDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeMaterialNameChangedActivity(String performedBy, String performedBySessionId, MaterialDto materialDtoBeforeChange, String newName) {
        if (Objects.equals(materialDtoBeforeChange.getName(), newName)) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDtoBeforeChange);
        vo.setType(WorkspaceActivityType.MATERIAL_NAME_CHANGED);
        vo.setOldState(materialDtoBeforeChange.getName());
        vo.setNewState(newName);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeMaterialParentMaterialChangedActivity(String performedBy, String performedBySessionId, MaterialDto materialDtoBeforeChange, String newParentMaterialId) {
        if (Objects.equals(materialDtoBeforeChange.getParentMaterialId(), newParentMaterialId)) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDtoBeforeChange);
        vo.setType(WorkspaceActivityType.MATERIAL_PARENT_MATERIAL_CHANGED);
        vo.setOldState(materialDtoBeforeChange.getParentMaterialId());
        vo.setNewState(newParentMaterialId);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeMaterialAccessTypeChangedActivity(String performedBy, String performedBySessionId, MaterialDto materialDtoBeforeChange, MaterialAccessType newMaterialAccessType) {
        if (Objects.equals(materialDtoBeforeChange.getMaterialAccessType(), newMaterialAccessType)) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDtoBeforeChange);
        vo.setType(WorkspaceActivityType.MATERIAL_ACCESS_TYPE_CHANGED);
        Optional.of(materialDtoBeforeChange).map(MaterialDto::getMaterialAccessType).map(MaterialAccessType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(newMaterialAccessType).map(MaterialAccessType::name).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeMaterialDeletedActivity(String performedBy, String performedBySessionId, MaterialDto materialDtoBeforeDelete) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDtoBeforeDelete);
        vo.setType(WorkspaceActivityType.MATERIAL_DELETED);
        vo.setOldState(materialDtoBeforeDelete.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeMaterialAccessGivenActivity(String performedBy, String performedBySessionId, MaterialDto materialDto, String accountId) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDto);
        vo.setType(WorkspaceActivityType.MATERIAL_ACCESS_GIVEN);
        vo.setRelatedObjectId(accountId);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeMaterialAccessRevokedActivity(String performedBy, String performedBySessionId, MaterialDto materialDto, String accountId) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, materialDto);
        vo.setType(WorkspaceActivityType.MATERIAL_ACCESS_REVOKED);
        vo.setRelatedObjectId(accountId);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, MaterialDto materialDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(materialDto.getWorkspaceId())
                .materialId(materialDto.getMaterialId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(materialDto.getMaterialId())
                .build();
    }
}
