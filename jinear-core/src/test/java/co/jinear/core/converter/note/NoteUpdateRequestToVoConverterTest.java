package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.note.NoteUpdateRequest;
import co.jinear.core.model.vo.note.NoteUpdateVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteUpdateRequestToVoConverterTest extends BaseTest {

    private NoteUpdateRequestToVoConverter noteUpdateRequestToVoConverter;

    @BeforeEach
    void setUp() {
        noteUpdateRequestToVoConverter = Mappers.getMapper(NoteUpdateRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NoteUpdateRequest noteUpdateRequest = new NoteUpdateRequest();
        noteUpdateRequest.setNoteId("note-1");
        noteUpdateRequest.setTitle("Roadmap");

        NoteUpdateVo noteUpdateVo = noteUpdateRequestToVoConverter.convert(noteUpdateRequest, "account-1", "session-1");

        assertThat(noteUpdateVo.getNoteId()).isEqualTo("note-1");
        assertThat(noteUpdateVo.getTitle()).isEqualTo("Roadmap");
        assertThat(noteUpdateVo.getPerformedBy()).isEqualTo("account-1");
        assertThat(noteUpdateVo.getPerformedBySessionId()).isEqualTo("session-1");
    }
}
