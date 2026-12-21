package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.request.material.MaterialInitializeFolderRequest;
import co.jinear.core.model.vo.material.MaterialFolderInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialInitializeFolderRequestToVoConverterTest extends BaseTest {

    private final MaterialInitializeFolderRequestToVoConverter converter = Mappers.getMapper(MaterialInitializeFolderRequestToVoConverter.class);

    @Test
    void should_map() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Designs");
        request.setIcon("folder");
        request.setColor("1C7ED6");
        request.setParentMaterialId("folder-1");
        request.setMaterialAccessType(MaterialAccessType.WORKSPACE_MEMBERS);

        MaterialFolderInitializeVo result = converter.convert(request, "workspace-1", "owner-1", "session-1");

        assertThat(result.getName()).isEqualTo("Designs");
        assertThat(result.getIcon()).isEqualTo("folder");
        assertThat(result.getColor()).isEqualTo("1C7ED6");
        assertThat(result.getParentMaterialId()).isEqualTo("folder-1");
        assertThat(result.getMaterialAccessType()).isEqualTo(MaterialAccessType.WORKSPACE_MEMBERS);
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getOwnerSessionId()).isEqualTo("session-1");
    }
}
