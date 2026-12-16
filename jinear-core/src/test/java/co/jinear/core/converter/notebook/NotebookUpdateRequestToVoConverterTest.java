package co.jinear.core.converter.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.request.notebook.NotebookUpdateRequest;
import co.jinear.core.model.vo.notebook.NotebookUpdateVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NotebookUpdateRequestToVoConverterTest extends BaseTest {

    private NotebookUpdateRequestToVoConverter notebookUpdateRequestToVoConverter;

    @BeforeEach
    void setUp() {
        notebookUpdateRequestToVoConverter = Mappers.getMapper(NotebookUpdateRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NotebookUpdateRequest notebookUpdateRequest = new NotebookUpdateRequest();
        notebookUpdateRequest.setNotebookId("notebook-1");
        notebookUpdateRequest.setTitle("Product");
        notebookUpdateRequest.setDescription("Product notes");
        notebookUpdateRequest.setVisibility(NotebookVisibilityType.PRIVATE);

        NotebookUpdateVo notebookUpdateVo = notebookUpdateRequestToVoConverter.convert(notebookUpdateRequest);

        assertThat(notebookUpdateVo.getNotebookId()).isEqualTo("notebook-1");
        assertThat(notebookUpdateVo.getTitle()).isEqualTo("Product");
        assertThat(notebookUpdateVo.getDescription()).isEqualTo("Product notes");
        assertThat(notebookUpdateVo.getVisibility()).isEqualTo(NotebookVisibilityType.PRIVATE);
    }
}
