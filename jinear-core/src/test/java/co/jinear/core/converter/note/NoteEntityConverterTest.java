package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteEntityConverterTest extends BaseTest {

    private NoteEntityConverter noteEntityConverter;

    @BeforeEach
    void setUp() {
        noteEntityConverter = Mappers.getMapper(NoteEntityConverter.class);
    }

    @Test
    void should_map() {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        noteInitializeVo.setNotebookId("notebook-1");
        noteInitializeVo.setWorkspaceId("workspace-1");
        noteInitializeVo.setOwnerId("account-1");
        noteInitializeVo.setOwnerSessionId("session-1");
        noteInitializeVo.setParentNoteId("note-parent");
        noteInitializeVo.setTitle("Roadmap");
        noteInitializeVo.setBodyState("AQID");

        Note note = noteEntityConverter.convert(noteInitializeVo);

        assertThat(note.getNotebookId()).isEqualTo("notebook-1");
        assertThat(note.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(note.getOwnerId()).isEqualTo("account-1");
        assertThat(note.getOwnerSessionId()).isEqualTo("session-1");
        assertThat(note.getParentNoteId()).isEqualTo("note-parent");
        assertThat(note.getTitle()).isEqualTo("Roadmap");
        assertThat(note.getNoteId()).isNull();
        assertThat(note.getRichTextId()).isNull();
    }
}
