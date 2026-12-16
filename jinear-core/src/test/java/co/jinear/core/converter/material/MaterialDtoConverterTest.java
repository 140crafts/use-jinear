package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.material.MaterialAccessDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.material.MaterialPathDto;
import co.jinear.core.model.dto.material.PathAwareMaterialDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.entity.material.MaterialAccess;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class MaterialDtoConverterTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String OWNER_ID = "owner-1";
    private static final String PARENT_MATERIAL_ID = "parent-1";
    private static final String MEDIA_ID = "media-1";
    private static final String NAME = "Report.pdf";
    private static final String ICON = "file";
    private static final String COLOR = "1C7ED6";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private AccessibleMediaDtoConverter accessibleMediaDtoConverter;
    @Mock
    private MaterialAccessDtoConverter materialAccessDtoConverter;
    @Mock
    private PlainAccountProfileDtoConverter plainAccountProfileDtoConverter;

    private MaterialDtoConverter materialDtoConverter;

    @BeforeEach
    void setUp() {
        materialDtoConverter = new MaterialDtoConverterImpl();
        ReflectionTestUtils.setField(materialDtoConverter, "accessibleMediaDtoConverter", accessibleMediaDtoConverter);
        ReflectionTestUtils.setField(materialDtoConverter, "materialAccessDtoConverter", materialAccessDtoConverter);
        ReflectionTestUtils.setField(materialDtoConverter, "plainAccountProfileDtoConverter", plainAccountProfileDtoConverter);
    }

    @Test
    void should_map_material_with_media_accesses_and_owner() {
        Date createdDate = new Date(1_000L);
        Date lastUpdatedDate = new Date(2_000L);
        Media media = new Media();
        Account owner = new Account();
        MaterialAccess materialAccess = new MaterialAccess();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        MaterialAccessDto materialAccessDto = new MaterialAccessDto();
        PlainAccountProfileDto ownerProfileDto = new PlainAccountProfileDto();
        Material material = new Material();
        material.setMaterialId(MATERIAL_ID);
        material.setWorkspaceId(WORKSPACE_ID);
        material.setOwnerId(OWNER_ID);
        material.setParentMaterialId(PARENT_MATERIAL_ID);
        material.setMediaId(MEDIA_ID);
        material.setMaterialType(MaterialType.FILE);
        material.setName(NAME);
        material.setIcon(ICON);
        material.setColor(COLOR);
        material.setMaterialAccessType(MaterialAccessType.GRAINED);
        material.setCreatedDate(createdDate);
        material.setLastUpdatedDate(lastUpdatedDate);
        material.setPassiveId(PASSIVE_ID);
        material.setMedia(media);
        material.setOwner(owner);
        material.setMaterialAccesses(Set.of(materialAccess));
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);
        when(materialAccessDtoConverter.map(materialAccess)).thenReturn(materialAccessDto);
        when(plainAccountProfileDtoConverter.map(owner)).thenReturn(ownerProfileDto);

        MaterialDto result = materialDtoConverter.convert(material);

        assertThat(result.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(result.getParentMaterialId()).isEqualTo(PARENT_MATERIAL_ID);
        assertThat(result.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(result.getMaterialType()).isEqualTo(MaterialType.FILE);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getIcon()).isEqualTo(ICON);
        assertThat(result.getColor()).isEqualTo(COLOR);
        assertThat(result.getMaterialAccessType()).isEqualTo(MaterialAccessType.GRAINED);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getLastUpdatedDate()).isEqualTo(lastUpdatedDate);
        assertThat(result.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(result.getMedia()).isSameAs(accessibleMediaDto);
        assertThat(result.getOwner()).isSameAs(ownerProfileDto);
        assertThat(result.getMaterialAccesses()).containsExactly(materialAccessDto);
    }

    @Test
    void should_map_folder_without_media_accesses_and_owner() {
        Material folder = new Material();
        folder.setMaterialId(MATERIAL_ID);
        folder.setMaterialType(MaterialType.FOLDER);

        MaterialDto result = materialDtoConverter.convert(folder);

        assertThat(result.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(result.getMaterialType()).isEqualTo(MaterialType.FOLDER);
        assertThat(result.getMedia()).isNull();
        assertThat(result.getOwner()).isNull();
        assertThat(result.getMaterialAccesses()).isNull();
    }

    @Test
    void should_map_null_material_to_null() {
        MaterialDto result = materialDtoConverter.convert(null);

        assertThat(result).isNull();
    }

    @Test
    void should_map_material_dto_and_path_to_path_aware_dto() {
        Date createdDate = new Date(1_000L);
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        PlainAccountProfileDto ownerProfileDto = new PlainAccountProfileDto();
        MaterialAccessDto materialAccessDto = new MaterialAccessDto();
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        materialDto.setOwnerId(OWNER_ID);
        materialDto.setParentMaterialId(PARENT_MATERIAL_ID);
        materialDto.setMediaId(MEDIA_ID);
        materialDto.setMaterialType(MaterialType.FILE);
        materialDto.setName(NAME);
        materialDto.setIcon(ICON);
        materialDto.setColor(COLOR);
        materialDto.setMaterialAccessType(MaterialAccessType.ANYONE_WITH_LINK);
        materialDto.setCreatedDate(createdDate);
        materialDto.setMedia(accessibleMediaDto);
        materialDto.setOwner(ownerProfileDto);
        Set<MaterialAccessDto> materialAccesses = new LinkedHashSet<>();
        materialAccesses.add(materialAccessDto);
        materialDto.setMaterialAccesses(materialAccesses);
        MaterialPathDto materialPath = MaterialPathDto.builder().materialId(MATERIAL_ID).fullPath("/Projects/Report.pdf").build();

        PathAwareMaterialDto result = materialDtoConverter.convert(materialDto, materialPath);

        assertThat(result.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(result.getParentMaterialId()).isEqualTo(PARENT_MATERIAL_ID);
        assertThat(result.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(result.getMaterialType()).isEqualTo(MaterialType.FILE);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getIcon()).isEqualTo(ICON);
        assertThat(result.getColor()).isEqualTo(COLOR);
        assertThat(result.getMaterialAccessType()).isEqualTo(MaterialAccessType.ANYONE_WITH_LINK);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getMedia()).isSameAs(accessibleMediaDto);
        assertThat(result.getOwner()).isSameAs(ownerProfileDto);
        assertThat(result.getMaterialAccesses()).containsExactly(materialAccessDto);
        assertThat(result.getMaterialPath()).isSameAs(materialPath);
    }

    @Test
    void should_map_path_aware_dto_with_path_only_when_material_dto_is_missing() {
        MaterialPathDto materialPath = MaterialPathDto.builder().materialId(MATERIAL_ID).build();

        PathAwareMaterialDto result = materialDtoConverter.convert(null, materialPath);

        assertThat(result.getMaterialPath()).isSameAs(materialPath);
        assertThat(result.getMaterialId()).isNull();
    }

    @Test
    void should_map_null_material_dto_and_null_path_to_null() {
        PathAwareMaterialDto result = materialDtoConverter.convert(null, null);

        assertThat(result).isNull();
    }
}
