package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.note.NoteCreateVo;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteCreateVoConverterTest extends BaseTest {

    private NoteCreateVoConverter noteCreateVoConverter;

    @BeforeEach
    void setUp() {
        noteCreateVoConverter = Mappers.getMapper(NoteCreateVoConverter.class);
    }

    @Test
    void should_map() {
        NoteCreateVo noteCreateVo = new NoteCreateVo();
        noteCreateVo.setWorkspaceId("workspace-1");
        noteCreateVo.setNotebookId("notebook-1");
        noteCreateVo.setParentNoteId("note-parent");
        noteCreateVo.setTitle("Roadmap");
        noteCreateVo.setBody("<p>Body</p>");

        NoteInitializeVo noteInitializeVo = noteCreateVoConverter.convert(noteCreateVo, "account-1", "session-1", "AQID");

        assertThat(noteInitializeVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(noteInitializeVo.getNotebookId()).isEqualTo("notebook-1");
        assertThat(noteInitializeVo.getParentNoteId()).isEqualTo("note-parent");
        assertThat(noteInitializeVo.getTitle()).isEqualTo("Roadmap");
        assertThat(noteInitializeVo.getOwnerId()).isEqualTo("account-1");
        assertThat(noteInitializeVo.getOwnerSessionId()).isEqualTo("session-1");
        assertThat(noteInitializeVo.getBodyState()).isEqualTo("AQID");
        assertThat(noteInitializeVo.getConversationId()).isNull();
    }
}
