package co.jinear.core.converter.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.note.Notebook;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.vo.notebook.NotebookInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NotebookEntityConverterTest extends BaseTest {

    private NotebookEntityConverter notebookEntityConverter;

    @BeforeEach
    void setUp() {
        notebookEntityConverter = Mappers.getMapper(NotebookEntityConverter.class);
    }

    @Test
    void should_map() {
        NotebookInitializeVo notebookInitializeVo = new NotebookInitializeVo();
        notebookInitializeVo.setWorkspaceId("workspace-1");
        notebookInitializeVo.setOwnerId("account-1");
        notebookInitializeVo.setTitle("Product");
        notebookInitializeVo.setDescription("Product notes");
        notebookInitializeVo.setVisibility(NotebookVisibilityType.SHARED);

        Notebook notebook = notebookEntityConverter.convert(notebookInitializeVo);

        assertThat(notebook.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(notebook.getOwnerId()).isEqualTo("account-1");
        assertThat(notebook.getTitle()).isEqualTo("Product");
        assertThat(notebook.getDescription()).isEqualTo("Product notes");
        assertThat(notebook.getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
        assertThat(notebook.getNotebookId()).isNull();
    }
}
