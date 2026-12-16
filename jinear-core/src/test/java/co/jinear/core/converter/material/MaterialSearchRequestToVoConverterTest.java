package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.material.MaterialSearchContentFilterType;
import co.jinear.core.model.enumtype.material.MaterialSearchSortType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.request.material.MaterialSearchRequest;
import co.jinear.core.model.vo.material.MaterialSearchVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialSearchRequestToVoConverterTest extends BaseTest {

    private final MaterialSearchRequestToVoConverter converter = Mappers.getMapper(MaterialSearchRequestToVoConverter.class);

    @Test
    void should_map() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setPage(2);
        request.setWorkspaceId("workspace-1");
        request.setParentMaterialId("folder-1");
        request.setMaterialSearchSortType(MaterialSearchSortType.values()[0]);
        request.setMaterialSearchContentFilterType(MaterialSearchContentFilterType.values()[0]);
        request.setMaterialType(MaterialType.FILE);

        MaterialSearchVo result = converter.convert(request, "perspective-1");

        assertThat(result.getPage()).isEqualTo(2);
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getParentMaterialId()).isEqualTo("folder-1");
        assertThat(result.getMaterialSearchSortType()).isEqualTo(MaterialSearchSortType.values()[0]);
        assertThat(result.getMaterialSearchContentFilterType()).isEqualTo(MaterialSearchContentFilterType.values()[0]);
        assertThat(result.getMaterialType()).isEqualTo(MaterialType.FILE);
        assertThat(result.getAccountIdPerspective()).isEqualTo("perspective-1");
    }
}
