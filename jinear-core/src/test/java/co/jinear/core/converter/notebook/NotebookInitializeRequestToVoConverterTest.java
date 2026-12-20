package co.jinear.core.converter.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.request.notebook.NotebookInitializeRequest;
import co.jinear.core.model.vo.notebook.NotebookInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NotebookInitializeRequestToVoConverterTest extends BaseTest {

    private NotebookInitializeRequestToVoConverter notebookInitializeRequestToVoConverter;

    @BeforeEach
    void setUp() {
        notebookInitializeRequestToVoConverter = Mappers.getMapper(NotebookInitializeRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NotebookInitializeRequest notebookInitializeRequest = new NotebookInitializeRequest();
        notebookInitializeRequest.setTitle("Product");
        notebookInitializeRequest.setDescription("Product notes");
        notebookInitializeRequest.setVisibility(NotebookVisibilityType.SHARED);

        NotebookInitializeVo notebookInitializeVo = notebookInitializeRequestToVoConverter.convert(notebookInitializeRequest, "workspace-1", "account-1", "session-1");

        assertThat(notebookInitializeVo.getTitle()).isEqualTo("Product");
        assertThat(notebookInitializeVo.getDescription()).isEqualTo("Product notes");
        assertThat(notebookInitializeVo.getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
        assertThat(notebookInitializeVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(notebookInitializeVo.getOwnerId()).isEqualTo("account-1");
        assertThat(notebookInitializeVo.getOwnerSessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_default_visibility_as_public_within_workspace() {
        NotebookInitializeRequest notebookInitializeRequest = new NotebookInitializeRequest();
        notebookInitializeRequest.setTitle("Product");

        NotebookInitializeVo notebookInitializeVo = notebookInitializeRequestToVoConverter.convert(notebookInitializeRequest, "workspace-1", "account-1", "session-1");

        assertThat(notebookInitializeVo.getVisibility()).isEqualTo(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
    }
}
