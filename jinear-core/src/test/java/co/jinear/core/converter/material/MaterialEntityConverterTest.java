package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.vo.material.MaterialFileInitializeVo;
import co.jinear.core.model.vo.material.MaterialFolderInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialEntityConverterTest extends BaseTest {

    private final MaterialEntityConverter converter = Mappers.getMapper(MaterialEntityConverter.class);

    @Test
    void should_map_file_vo_as_file_material() {
        MaterialFileInitializeVo vo = new MaterialFileInitializeVo();
        vo.setWorkspaceId("workspace-1");
        vo.setOwnerId("owner-1");
        vo.setParentMaterialId("folder-1");
        vo.setName("report.pdf");
        vo.setMaterialAccessType(MaterialAccessType.GRAINED);

        Material result = converter.convert(vo);

        assertThat(result.getMaterialType()).isEqualTo(MaterialType.FILE);
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getParentMaterialId()).isEqualTo("folder-1");
        assertThat(result.getName()).isEqualTo("report.pdf");
        assertThat(result.getMaterialAccessType()).isEqualTo(MaterialAccessType.GRAINED);
    }

    @Test
    void should_map_folder_vo_as_folder_material() {
        MaterialFolderInitializeVo vo = new MaterialFolderInitializeVo();
        vo.setWorkspaceId("workspace-1");
        vo.setOwnerId("owner-1");
        vo.setName("Designs");
        vo.setIcon("folder");
        vo.setColor("1C7ED6");
        vo.setMaterialAccessType(MaterialAccessType.WORKSPACE_MEMBERS);

        Material result = converter.convert(vo);

        assertThat(result.getMaterialType()).isEqualTo(MaterialType.FOLDER);
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getParentMaterialId()).isNull();
        assertThat(result.getName()).isEqualTo("Designs");
        assertThat(result.getIcon()).isEqualTo("folder");
        assertThat(result.getColor()).isEqualTo("1C7ED6");
        assertThat(result.getMaterialAccessType()).isEqualTo(MaterialAccessType.WORKSPACE_MEMBERS);
    }
}
