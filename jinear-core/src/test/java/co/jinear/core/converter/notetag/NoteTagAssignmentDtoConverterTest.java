package co.jinear.core.converter.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.notetag.NoteTagAssignmentDto;
import co.jinear.core.model.entity.note.NoteTag;
import co.jinear.core.model.entity.note.NoteTagAssignment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class NoteTagAssignmentDtoConverterTest extends BaseTest {

    private NoteTagAssignmentDtoConverter noteTagAssignmentDtoConverter;

    @BeforeEach
    void setUp() {
        NoteTagDtoConverter noteTagDtoConverter = Mappers.getMapper(NoteTagDtoConverter.class);
        noteTagAssignmentDtoConverter = Mappers.getMapper(NoteTagAssignmentDtoConverter.class);
        ReflectionTestUtils.setField(noteTagAssignmentDtoConverter, "noteTagDtoConverter", noteTagDtoConverter);
    }

    @Test
    void should_map() {
        NoteTag noteTag = new NoteTag();
        noteTag.setNoteTagId("note-tag-1");
        noteTag.setName("urgent");
        noteTag.setColor("F76707");
        NoteTagAssignment noteTagAssignment = new NoteTagAssignment();
        noteTagAssignment.setNoteTagAssignmentId("assignment-1");
        noteTagAssignment.setNoteId("note-1");
        noteTagAssignment.setNoteTagId("note-tag-1");
        noteTagAssignment.setNoteTag(noteTag);

        NoteTagAssignmentDto noteTagAssignmentDto = noteTagAssignmentDtoConverter.convert(noteTagAssignment);

        assertThat(noteTagAssignmentDto.getNoteTagAssignmentId()).isEqualTo("assignment-1");
        assertThat(noteTagAssignmentDto.getNoteId()).isEqualTo("note-1");
        assertThat(noteTagAssignmentDto.getNoteTagId()).isEqualTo("note-tag-1");
        assertThat(noteTagAssignmentDto.getNoteTag().getNoteTagId()).isEqualTo("note-tag-1");
        assertThat(noteTagAssignmentDto.getNoteTag().getName()).isEqualTo("urgent");
        assertThat(noteTagAssignmentDto.getNoteTag().getColor()).isEqualTo("F76707");
    }
}
