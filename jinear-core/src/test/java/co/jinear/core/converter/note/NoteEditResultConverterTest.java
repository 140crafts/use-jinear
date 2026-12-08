package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.note.NoteEditResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoteEditResultConverterTest extends BaseTest {

    private NoteEditResultConverter noteEditResultConverter;

    @BeforeEach
    void setUp() {
        noteEditResultConverter = new NoteEditResultConverter();
    }

    @Test
    void should_map_note_id_url_and_changed_flag() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId("note-1");
        noteDto.setUrl("https://app.jinear.co/acme/notebook/nb-1/note/note-1");

        NoteEditResultDto noteEditResultDto = noteEditResultConverter.convert(noteDto, true);

        assertThat(noteEditResultDto.getNoteId()).isEqualTo("note-1");
        assertThat(noteEditResultDto.getUrl()).isEqualTo("https://app.jinear.co/acme/notebook/nb-1/note/note-1");
        assertThat(noteEditResultDto.isChanged()).isTrue();
    }
}
