package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.request.material.MaterialTextSearchRequest;
import co.jinear.core.model.vo.material.MaterialFtsSearchVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialTextSearchRequestToVoConverterTest extends BaseTest {

    private final MaterialTextSearchRequestToVoConverter converter = Mappers.getMapper(MaterialTextSearchRequestToVoConverter.class);

    @Test
    void should_map() {
        MaterialTextSearchRequest request = new MaterialTextSearchRequest();
        request.setQuery("report");
        request.setMaterialType(MaterialType.FOLDER);

        MaterialFtsSearchVo result = converter.map(request, "workspace-1", "account-1", true, 3);

        assertThat(result.getQuery()).isEqualTo("report");
        assertThat(result.getMaterialType()).isEqualTo(MaterialType.FOLDER);
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getAccountId()).isEqualTo("account-1");
        assertThat(result.isWorkspaceAdmin()).isTrue();
        assertThat(result.getPage()).isEqualTo(3);
    }
}
