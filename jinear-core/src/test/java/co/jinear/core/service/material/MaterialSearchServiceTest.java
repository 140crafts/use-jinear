package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.material.MaterialDtoConverter;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.entity.material.MaterialFts;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.vo.material.MaterialFtsSearchVo;
import co.jinear.core.model.vo.material.MaterialSearchVo;
import co.jinear.core.repository.material.MaterialFtsSearchRepository;
import co.jinear.core.repository.material.MaterialSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialSearchServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "ws";
    private static final String ACCOUNT_ID = "acc";

    @Mock
    private MaterialSearchRepository materialSearchRepository;
    @Mock
    private MaterialDtoConverter materialDtoConverter;
    @Mock
    private MaterialFtsSearchRepository materialFtsSearchRepository;
    @Mock
    private MaterialRetrieveService materialRetrieveService;

    private MaterialSearchService materialSearchService;

    @BeforeEach
    void setUp() {
        materialSearchService = new MaterialSearchService(
                materialSearchRepository,
                materialDtoConverter,
                materialFtsSearchRepository,
                materialRetrieveService
        );
    }

    @Test
    void should_search_materials_and_convert_every_entity() {
        MaterialSearchVo materialSearchVo = new MaterialSearchVo();
        Material material = new Material();
        MaterialDto materialDto = buildMaterial("m1");
        Page<Material> entityPage = new PageImpl<>(List.of(material));
        when(materialSearchRepository.search(materialSearchVo)).thenReturn(entityPage);
        when(materialDtoConverter.convert(material)).thenReturn(materialDto);

        Page<MaterialDto> result = materialSearchService.search(materialSearchVo);

        assertThat(result.getContent()).containsExactly(materialDto);
    }

    @Test
    void should_return_an_empty_page_without_a_query_when_search_text_is_blank() {
        Page<MaterialDto> result = materialSearchService.searchText(buildSearchVo("   ", null));

        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(materialFtsSearchRepository, materialRetrieveService);
    }

    @Test
    void should_return_an_empty_page_without_a_query_when_search_text_is_null() {
        Page<MaterialDto> result = materialSearchService.searchText(buildSearchVo(null, null));

        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(materialFtsSearchRepository, materialRetrieveService);
    }

    @Test
    void should_return_materials_in_rank_order_from_one_batch_read() {
        Pageable pageable = PageRequest.of(0, 50);
        Page<MaterialFts> ranked = new PageImpl<>(List.of(buildFts("m3"), buildFts("m1"), buildFts("m2")), pageable, 3);
        when(materialFtsSearchRepository.search(anyString(), anyString(), isNull(), anyString(), anyBoolean(), any(Pageable.class))).thenReturn(ranked);
        when(materialRetrieveService.retrieveAll(List.of("m3", "m1", "m2"))).thenReturn(List.of(buildMaterial("m1"), buildMaterial("m2"), buildMaterial("m3")));

        Page<MaterialDto> result = materialSearchService.searchText(buildSearchVo("report", null));

        assertThat(result.getContent()).extracting(MaterialDto::getMaterialId).containsExactly("m3", "m1", "m2");
        assertThat(result.getTotalElements()).isEqualTo(3);
    }

    @Test
    void should_leave_out_a_material_deleted_between_the_two_reads() {
        Pageable pageable = PageRequest.of(0, 50);
        Page<MaterialFts> ranked = new PageImpl<>(List.of(buildFts("m1"), buildFts("gone")), pageable, 2);
        when(materialFtsSearchRepository.search(anyString(), anyString(), isNull(), anyString(), anyBoolean(), any(Pageable.class))).thenReturn(ranked);
        when(materialRetrieveService.retrieveAll(List.of("m1", "gone"))).thenReturn(List.of(buildMaterial("m1")));

        Page<MaterialDto> result = materialSearchService.searchText(buildSearchVo("report", null));

        assertThat(result.getContent()).extracting(MaterialDto::getMaterialId).containsExactly("m1");
    }

    @Test
    void should_pass_the_type_filter_as_its_stored_value() {
        when(materialFtsSearchRepository.search(anyString(), anyString(), eq(1), anyString(), anyBoolean(), any(Pageable.class))).thenReturn(Page.empty());

        materialSearchService.searchText(buildSearchVo("design", MaterialType.FOLDER));

        verify(materialFtsSearchRepository).search(eq("design"), eq(WORKSPACE_ID), eq(1), eq(ACCOUNT_ID), eq(false), any(Pageable.class));
    }

    private MaterialFtsSearchVo buildSearchVo(String query, MaterialType materialType) {
        MaterialFtsSearchVo materialFtsSearchVo = new MaterialFtsSearchVo();
        materialFtsSearchVo.setQuery(query);
        materialFtsSearchVo.setMaterialType(materialType);
        materialFtsSearchVo.setWorkspaceId(WORKSPACE_ID);
        materialFtsSearchVo.setAccountId(ACCOUNT_ID);
        return materialFtsSearchVo;
    }

    private MaterialFts buildFts(String materialId) {
        MaterialFts materialFts = new MaterialFts();
        materialFts.setMaterialId(materialId);
        return materialFts;
    }

    private MaterialDto buildMaterial(String materialId) {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(materialId);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        materialDto.setMaterialType(MaterialType.FILE);
        return materialDto;
    }
}
