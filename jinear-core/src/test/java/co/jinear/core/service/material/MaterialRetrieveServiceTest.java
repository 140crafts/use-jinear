package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.material.MaterialDtoConverter;
import co.jinear.core.converter.material.MaterialTypeConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.material.MaterialPathDto;
import co.jinear.core.model.dto.material.PathAwareMaterialDto;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.repository.material.MaterialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialRetrieveServiceTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private MaterialRepository materialRepository;
    @Mock
    private MaterialDtoConverter materialDtoConverter;
    @Mock
    private MaterialTypeConverter materialTypeConverter;

    private MaterialRetrieveService materialRetrieveService;

    @BeforeEach
    void setUp() {
        materialRetrieveService = new MaterialRetrieveService(
                materialRepository,
                materialDtoConverter,
                materialTypeConverter
        );
    }

    @Test
    void should_retrieve_material_by_id() {
        Material material = new Material();
        MaterialDto materialDto = new MaterialDto();
        when(materialRepository.findByMaterialIdAndPassiveIdIsNull(MATERIAL_ID)).thenReturn(Optional.of(material));
        when(materialDtoConverter.convert(material)).thenReturn(materialDto);

        MaterialDto result = materialRetrieveService.retrieve(MATERIAL_ID);

        assertThat(result).isSameAs(materialDto);
    }

    @Test
    void should_throw_exception_when_material_is_not_found() {
        when(materialRepository.findByMaterialIdAndPassiveIdIsNull(MATERIAL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> materialRetrieveService.retrieve(MATERIAL_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_material_by_id_and_type() {
        Material material = new Material();
        MaterialDto materialDto = new MaterialDto();
        when(materialRepository.findByMaterialIdAndMaterialTypeAndPassiveIdIsNull(MATERIAL_ID, MaterialType.FILE)).thenReturn(Optional.of(material));
        when(materialDtoConverter.convert(material)).thenReturn(materialDto);

        MaterialDto result = materialRetrieveService.retrieve(MATERIAL_ID, MaterialType.FILE);

        assertThat(result).isSameAs(materialDto);
    }

    @Test
    void should_throw_exception_when_material_of_the_type_is_not_found() {
        when(materialRepository.findByMaterialIdAndMaterialTypeAndPassiveIdIsNull(MATERIAL_ID, MaterialType.FILE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> materialRetrieveService.retrieve(MATERIAL_ID, MaterialType.FILE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_list_without_a_query_when_no_ids_are_given() {
        List<MaterialDto> result = materialRetrieveService.retrieveAll(List.of());

        assertThat(result).isEmpty();
        verifyNoInteractions(materialRepository);
    }

    @Test
    void should_retrieve_all_materials_by_ids_in_one_query() {
        Material first = new Material();
        Material second = new Material();
        MaterialDto firstDto = new MaterialDto();
        MaterialDto secondDto = new MaterialDto();
        when(materialRepository.findAllByMaterialIdInAndPassiveIdIsNull(List.of("a", "b"))).thenReturn(List.of(first, second));
        when(materialDtoConverter.convert(first)).thenReturn(firstDto);
        when(materialDtoConverter.convert(second)).thenReturn(secondDto);

        List<MaterialDto> result = materialRetrieveService.retrieveAll(List.of("a", "b"));

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void should_retrieve_entity_by_id() {
        Material material = new Material();
        when(materialRepository.findByMaterialIdAndPassiveIdIsNull(MATERIAL_ID)).thenReturn(Optional.of(material));

        Material result = materialRetrieveService.retrieveEntity(MATERIAL_ID);

        assertThat(result).isSameAs(material);
    }

    @Test
    void should_throw_exception_when_entity_is_not_found() {
        when(materialRepository.findByMaterialIdAndPassiveIdIsNull(MATERIAL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> materialRetrieveService.retrieveEntity(MATERIAL_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_optional_entity_without_throwing() {
        when(materialRepository.findByMaterialIdAndPassiveIdIsNull(MATERIAL_ID)).thenReturn(Optional.empty());

        Optional<Material> result = materialRetrieveService.retrieveEntityOptional(MATERIAL_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_report_existence_in_workspace_from_repository() {
        when(materialRepository.existsByMaterialIdAndWorkspaceIdAndPassiveIdIsNull(MATERIAL_ID, WORKSPACE_ID)).thenReturn(true);

        boolean result = materialRetrieveService.existsByMaterialIdAndWorkspaceId(MATERIAL_ID, WORKSPACE_ID);

        assertThat(result).isTrue();
    }

    @Test
    void should_accept_material_type_when_it_exists() {
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndPassiveIdIsNull(MATERIAL_ID, MaterialType.FOLDER)).thenReturn(true);

        assertThatCode(() -> materialRetrieveService.validateMaterialType(MATERIAL_ID, MaterialType.FOLDER))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_material_type_does_not_exist() {
        when(materialRepository.existsByMaterialIdAndMaterialTypeAndPassiveIdIsNull(MATERIAL_ID, MaterialType.FOLDER)).thenReturn(false);

        assertThatThrownBy(() -> materialRetrieveService.validateMaterialType(MATERIAL_ID, MaterialType.FOLDER))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_path_aware_material_with_joined_full_path() {
        Material material = new Material();
        MaterialDto materialDto = new MaterialDto();
        PathAwareMaterialDto pathAwareMaterialDto = new PathAwareMaterialDto();
        Object[] rootRow = new Object[]{"root", null, "Root", 1};
        Object[] leafRow = new Object[]{MATERIAL_ID, "root", "Leaf", 0};
        List<Object[]> pathData = List.of(rootRow, leafRow);
        when(materialRepository.findByMaterialIdAndPassiveIdIsNull(MATERIAL_ID)).thenReturn(Optional.of(material));
        when(materialDtoConverter.convert(material)).thenReturn(materialDto);
        when(materialRepository.findMaterialPath(MATERIAL_ID)).thenReturn(pathData);
        when(materialTypeConverter.convertToEntityAttribute(1)).thenReturn(MaterialType.FOLDER);
        when(materialTypeConverter.convertToEntityAttribute(0)).thenReturn(MaterialType.FILE);
        when(materialDtoConverter.convert(any(MaterialDto.class), any(MaterialPathDto.class))).thenReturn(pathAwareMaterialDto);

        PathAwareMaterialDto result = materialRetrieveService.retrievePathAware(MATERIAL_ID);

        ArgumentCaptor<MaterialPathDto> captor = ArgumentCaptor.forClass(MaterialPathDto.class);
        verify(materialDtoConverter).convert(any(MaterialDto.class), captor.capture());
        MaterialPathDto pathDto = captor.getValue();
        assertThat(result).isSameAs(pathAwareMaterialDto);
        assertThat(pathDto.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(pathDto.getFullPath()).isEqualTo("Root / Leaf");
        assertThat(pathDto.getPath()).extracting("materialId").containsExactly("root", MATERIAL_ID);
        assertThat(pathDto.getPath()).extracting("materialType").containsExactly(MaterialType.FOLDER, MaterialType.FILE);
    }

    @Test
    void should_retrieve_deleted_materials_whose_media_is_pending_deletion() {
        Material material = new Material();
        Page<Material> page = new PageImpl<>(List.of(material));
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        when(materialRepository.findAllByMaterialTypeAndPassiveIdIsNotNullAndMedia_PassiveIdIsNull(any(MaterialType.class), any(Pageable.class))).thenReturn(page);

        Page<Material> result = materialRetrieveService.retrieveDeletedMaterialWithMediaPendingForDeletion(3);

        verify(materialRepository).findAllByMaterialTypeAndPassiveIdIsNotNullAndMedia_PassiveIdIsNull(any(MaterialType.class), captor.capture());
        assertThat(result.getContent()).containsExactly(material);
        assertThat(captor.getValue().getPageNumber()).isEqualTo(3);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void should_find_that_a_material_is_its_own_container() {
        boolean result = materialRetrieveService.isMaterialOrInsideMaterial("folder-a", "folder-a");

        assertThat(result).isTrue();
        verifyNoInteractions(materialRepository);
    }

    @Test
    void should_find_a_container_among_the_parent_folders() {
        givenParent("folder-c", "folder-b");
        givenParent("folder-b", "folder-a");

        boolean result = materialRetrieveService.isMaterialOrInsideMaterial("folder-c", "folder-a");

        assertThat(result).isTrue();
    }

    @Test
    void should_not_find_a_container_that_is_not_among_the_parent_folders() {
        givenParent("folder-c", "folder-b");
        givenParent("folder-b", null);

        boolean result = materialRetrieveService.isMaterialOrInsideMaterial("folder-c", "folder-a");

        assertThat(result).isFalse();
    }

    @Test
    void should_stop_when_the_parent_folders_already_form_a_loop() {
        givenParent("folder-c", "folder-b");
        givenParent("folder-b", "folder-c");

        boolean result = materialRetrieveService.isMaterialOrInsideMaterial("folder-c", "folder-a");

        assertThat(result).isFalse();
    }

    private void givenParent(String materialId, String parentMaterialId) {
        Material material = new Material();
        material.setMaterialId(materialId);
        material.setParentMaterialId(parentMaterialId);
        when(materialRepository.findByMaterialIdAndPassiveIdIsNull(materialId)).thenReturn(Optional.of(material));
    }
}
