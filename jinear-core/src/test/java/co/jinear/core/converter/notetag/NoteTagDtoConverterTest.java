package co.jinear.core.converter.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.entity.note.NoteTag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class NoteTagDtoConverterTest extends BaseTest {

    private static final Date CREATED_DATE = new Date(1_700_000_000_000L);

    private NoteTagDtoConverter noteTagDtoConverter;

    @BeforeEach
    void setUp() {
        noteTagDtoConverter = Mappers.getMapper(NoteTagDtoConverter.class);
    }

    @Test
    void should_map() {
        NoteTag noteTag = new NoteTag();
        noteTag.setNoteTagId("note-tag-1");
        noteTag.setNotebookId("notebook-1");
        noteTag.setWorkspaceId("workspace-1");
        noteTag.setName("urgent");
        noteTag.setColor("F76707");
        noteTag.setCreatedDate(CREATED_DATE);

        NoteTagDto noteTagDto = noteTagDtoConverter.convert(noteTag);

        assertThat(noteTagDto.getNoteTagId()).isEqualTo("note-tag-1");
        assertThat(noteTagDto.getNotebookId()).isEqualTo("notebook-1");
        assertThat(noteTagDto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(noteTagDto.getName()).isEqualTo("urgent");
        assertThat(noteTagDto.getColor()).isEqualTo("F76707");
        assertThat(noteTagDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(noteTagDto.getPassiveId()).isNull();
    }
}
