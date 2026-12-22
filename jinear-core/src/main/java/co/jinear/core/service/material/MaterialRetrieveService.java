package co.jinear.core.service.material;

import co.jinear.core.converter.material.MaterialDtoConverter;
import co.jinear.core.converter.material.MaterialTypeConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.material.MaterialPathDto;
import co.jinear.core.model.dto.material.MaterialPathItemDto;
import co.jinear.core.model.dto.material.PathAwareMaterialDto;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.repository.material.MaterialRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialRetrieveService {

    private final MaterialRepository materialRepository;
    private final MaterialDtoConverter materialDtoConverter;
    private final MaterialTypeConverter materialTypeConverter;

    public MaterialDto retrieve(String materialId) {
        log.info("Retrieve material has started. materialId: {}", materialId);
        return materialRepository.findByMaterialIdAndPassiveIdIsNull(materialId)
                .map(materialDtoConverter::convert)
                .orElseThrow(NotFoundException::new);
    }

    public MaterialDto retrieve(String materialId, MaterialType materialType) {
        log.info("Retrieve material has started. materialId: {}, materialType: {}", materialId, materialType);
        return materialRepository.findByMaterialIdAndMaterialTypeAndPassiveIdIsNull(materialId, materialType)
                .map(materialDtoConverter::convert)
                .orElseThrow(NotFoundException::new);
    }

    public List<MaterialDto> retrieveAll(List<String> materialIds) {
        if (materialIds.isEmpty()) {
            return List.of();
        }
        return materialRepository.findAllByMaterialIdInAndPassiveIdIsNull(materialIds)
                .stream()
                .map(materialDtoConverter::convert)
                .toList();
    }

    public Material retrieveEntity(String materialId) {
        return materialRepository.findByMaterialIdAndPassiveIdIsNull(materialId)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<Material> retrieveEntityOptional(String materialId) {
        return materialRepository.findByMaterialIdAndPassiveIdIsNull(materialId);
    }

    public boolean existsByMaterialIdAndWorkspaceId(String materialId, String workspaceId) {
        log.info("Exists by material id and workspace id has started. materialId: {}, workspaceId: {}", materialId, workspaceId);
        return materialRepository.existsByMaterialIdAndWorkspaceIdAndPassiveIdIsNull(materialId, workspaceId);
    }

    public void validateMaterialType(String materialId, MaterialType materialType) {
        log.info("Validate material type has started. materialId: {}, materialType: {}", materialId, materialType);
        boolean exists = materialRepository.existsByMaterialIdAndMaterialTypeAndPassiveIdIsNull(materialId, materialType);
        if (!exists) {
            log.info("Material not found. materialId: {}, materialType: {}", materialId, materialType);
            throw new NotFoundException();
        }
    }

    public boolean isMaterialOrInsideMaterial(String materialId, String containerMaterialId) {
        log.info("Is material or inside material has started. materialId: {}, containerMaterialId: {}", materialId, containerMaterialId);
        Set<String> visitedMaterialIds = new HashSet<>();
        String currentMaterialId = materialId;
        while (Objects.nonNull(currentMaterialId) && visitedMaterialIds.add(currentMaterialId)) {
            if (currentMaterialId.equals(containerMaterialId)) {
                return true;
            }
            currentMaterialId = materialRepository.findByMaterialIdAndPassiveIdIsNull(currentMaterialId)
                    .map(Material::getParentMaterialId)
                    .orElse(null);
        }
        return false;
    }

    public PathAwareMaterialDto retrievePathAware(String materialId) {
        log.info("Retrieve detailed material has started. materialId: {}", materialId);
        MaterialDto materialDto = retrieve(materialId);
        MaterialPathDto materialPath = getMaterialPath(materialId);
        return materialDtoConverter.convert(materialDto, materialPath);
    }

    public Page<Material> retrieveDeletedMaterialWithMediaPendingForDeletion(int page) {
        log.info("Retrieve deleted material with media pending for deletion has started. page: {}", page);
        return materialRepository.findAllByMaterialTypeAndPassiveIdIsNotNullAndMedia_PassiveIdIsNull(MaterialType.FILE, PageRequest.of(page, 100));
    }

    private MaterialPathDto getMaterialPath(String materialId) {
        log.info("Get material path has started. materialId: {}", materialId);
        List<Object[]> pathData = materialRepository.findMaterialPath(materialId);

        List<MaterialPathItemDto> path = pathData.stream()
                .map(row -> MaterialPathItemDto.builder()
                        .materialId((String) row[0])
                        .parentMaterialId((String) row[1])
                        .name((String) row[2])
                        .materialType(materialTypeConverter.convertToEntityAttribute((int) row[3]))
                        .build())
                .toList();

        return MaterialPathDto.builder()
                .materialId(materialId)
                .path(path)
                .fullPath(path.stream()
                        .map(MaterialPathItemDto::getName)
                        .collect(Collectors.joining(" / ")))
                .build();
    }
}
