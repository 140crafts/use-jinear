package co.jinear.core.converter.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.notetag.NoteTagUpdateRequest;
import co.jinear.core.model.vo.notetag.NoteTagUpdateVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteTagUpdateRequestToVoConverterTest extends BaseTest {

    private NoteTagUpdateRequestToVoConverter noteTagUpdateRequestToVoConverter;

    @BeforeEach
    void setUp() {
        noteTagUpdateRequestToVoConverter = Mappers.getMapper(NoteTagUpdateRequestToVoConverter.class);
    }

    @Test
    void should_map() {
        NoteTagUpdateRequest noteTagUpdateRequest = new NoteTagUpdateRequest();
        noteTagUpdateRequest.setNoteTagId("note-tag-1");
        noteTagUpdateRequest.setName("critical");
        noteTagUpdateRequest.setColor("C92A2A");

        NoteTagUpdateVo noteTagUpdateVo = noteTagUpdateRequestToVoConverter.convert(noteTagUpdateRequest, "account-1", "session-1");

        assertThat(noteTagUpdateVo.getNoteTagId()).isEqualTo("note-tag-1");
        assertThat(noteTagUpdateVo.getName()).isEqualTo("critical");
        assertThat(noteTagUpdateVo.getColor()).isEqualTo("C92A2A");
        assertThat(noteTagUpdateVo.getPerformedBy()).isEqualTo("account-1");
        assertThat(noteTagUpdateVo.getPerformedBySessionId()).isEqualTo("session-1");
    }
}
