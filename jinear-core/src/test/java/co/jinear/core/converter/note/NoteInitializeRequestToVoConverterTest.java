package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.note.NoteInitializeRequest;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteInitializeRequestToVoConverterTest extends BaseTest {

    private NoteInitializeRequestToVoConverter noteInitializeRequestToVoConverter;

    @BeforeEach
    void setUp() {
        noteInitializeRequestToVoConverter = Mappers.getMapper(NoteInitializeRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NoteInitializeRequest noteInitializeRequest = new NoteInitializeRequest();
        noteInitializeRequest.setConversationId("conversation-1");
        noteInitializeRequest.setNotebookId("notebook-1");
        noteInitializeRequest.setParentNoteId("note-parent");
        noteInitializeRequest.setTitle("Roadmap");
        noteInitializeRequest.setBodyState("AQID");

        NoteInitializeVo noteInitializeVo = noteInitializeRequestToVoConverter.convert(noteInitializeRequest, "workspace-1", "account-1", "session-1");

        assertThat(noteInitializeVo.getConversationId()).isEqualTo("conversation-1");
        assertThat(noteInitializeVo.getNotebookId()).isEqualTo("notebook-1");
        assertThat(noteInitializeVo.getParentNoteId()).isEqualTo("note-parent");
        assertThat(noteInitializeVo.getTitle()).isEqualTo("Roadmap");
        assertThat(noteInitializeVo.getBodyState()).isEqualTo("AQID");
        assertThat(noteInitializeVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(noteInitializeVo.getOwnerId()).isEqualTo("account-1");
        assertThat(noteInitializeVo.getOwnerSessionId()).isEqualTo("session-1");
    }
}
