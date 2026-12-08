package co.jinear.core.converter.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.note.NoteTag;
import co.jinear.core.model.vo.notetag.NoteTagInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteTagEntityConverterTest extends BaseTest {

    private NoteTagEntityConverter noteTagEntityConverter;

    @BeforeEach
    void setUp() {
        noteTagEntityConverter = Mappers.getMapper(NoteTagEntityConverter.class);
    }

    @Test
    void should_map() {
        NoteTagInitializeVo noteTagInitializeVo = new NoteTagInitializeVo();
        noteTagInitializeVo.setNotebookId("notebook-1");
        noteTagInitializeVo.setWorkspaceId("workspace-1");
        noteTagInitializeVo.setName("urgent");
        noteTagInitializeVo.setColor("F76707");

        NoteTag noteTag = noteTagEntityConverter.convert(noteTagInitializeVo);

        assertThat(noteTag.getNotebookId()).isEqualTo("notebook-1");
        assertThat(noteTag.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(noteTag.getName()).isEqualTo("urgent");
        assertThat(noteTag.getColor()).isEqualTo("F76707");
        assertThat(noteTag.getNoteTagId()).isNull();
    }
}
