package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.request.material.MaterialInitializeFileUploadRequest;
import co.jinear.core.model.vo.material.MaterialFileInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialInitializeFileUploadRequestToVoConverterTest extends BaseTest {

    private final MaterialInitializeFileUploadRequestToVoConverter converter = Mappers.getMapper(MaterialInitializeFileUploadRequestToVoConverter.class);

    @Test
    void should_map() {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("report.pdf");
        request.setParentMaterialId("folder-1");
        request.setContentType("application/pdf");
        request.setFileSize(2048L);
        request.setMaterialAccessType(MaterialAccessType.GRAINED);

        MaterialFileInitializeVo result = converter.convert(request, "workspace-1", "owner-1", "session-1");

        assertThat(result.getName()).isEqualTo("report.pdf");
        assertThat(result.getParentMaterialId()).isEqualTo("folder-1");
        assertThat(result.getContentType()).isEqualTo("application/pdf");
        assertThat(result.getFileSize()).isEqualTo(2048L);
        assertThat(result.getMaterialAccessType()).isEqualTo(MaterialAccessType.GRAINED);
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getOwnerSessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_defaults_of_the_request() {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("notes.txt");
        request.setFileSize(10L);

        MaterialFileInitializeVo result = converter.convert(request, "workspace-1", "owner-1", "session-1");

        assertThat(result.getMaterialAccessType()).isEqualTo(MaterialAccessType.OWNER_ONLY);
        assertThat(result.getContentType()).isEqualTo(request.getContentType());
    }
}
