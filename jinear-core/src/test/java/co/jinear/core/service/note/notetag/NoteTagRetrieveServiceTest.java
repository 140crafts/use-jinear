package co.jinear.core.service.note.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notetag.NoteTagDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.entity.note.NoteTag;
import co.jinear.core.repository.notetag.NoteTagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class NoteTagRetrieveServiceTest extends BaseTest {

    private static final String NOTE_TAG_ID = "note-tag-1";
    private static final String NOTEBOOK_ID = "notebook-1";

    @Mock
    private NoteTagRepository noteTagRepository;
    @Mock
    private NoteTagDtoConverter noteTagDtoConverter;

    private NoteTagRetrieveService noteTagRetrieveService;

    @BeforeEach
    void setUp() {
        noteTagRetrieveService = new NoteTagRetrieveService(
                noteTagRepository,
                noteTagDtoConverter
        );
    }

    @Test
    void should_retrieve_active_note_tag() {
        NoteTag noteTag = new NoteTag();
        NoteTagDto noteTagDto = new NoteTagDto();
        when(noteTagRepository.findByNoteTagIdAndPassiveIdIsNull(NOTE_TAG_ID)).thenReturn(Optional.of(noteTag));
        when(noteTagDtoConverter.convert(noteTag)).thenReturn(noteTagDto);

        NoteTagDto result = noteTagRetrieveService.retrieve(NOTE_TAG_ID);

        assertThat(result).isSameAs(noteTagDto);
    }

    @Test
    void should_throw_exception_when_note_tag_does_not_exist() {
        when(noteTagRepository.findByNoteTagIdAndPassiveIdIsNull(NOTE_TAG_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteTagRetrieveService.retrieve(NOTE_TAG_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_note_tag_entity() {
        NoteTag noteTag = new NoteTag();
        when(noteTagRepository.findByNoteTagIdAndPassiveIdIsNull(NOTE_TAG_ID)).thenReturn(Optional.of(noteTag));

        NoteTag result = noteTagRetrieveService.retrieveEntity(NOTE_TAG_ID);

        assertThat(result).isSameAs(noteTag);
    }

    @Test
    void should_throw_exception_when_note_tag_entity_does_not_exist() {
        when(noteTagRepository.findByNoteTagIdAndPassiveIdIsNull(NOTE_TAG_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteTagRetrieveService.retrieveEntity(NOTE_TAG_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_tell_whether_tag_is_active_in_notebook() {
        when(noteTagRepository.existsByNoteTagIdAndNotebookIdAndPassiveIdIsNull(NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(false);

        boolean exists = noteTagRetrieveService.existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID);

        assertThat(exists).isFalse();
    }

    @Test
    void should_retrieve_notebook_tags_in_repository_order() {
        NoteTag newerNoteTag = new NoteTag();
        NoteTag olderNoteTag = new NoteTag();
        NoteTagDto newerNoteTagDto = new NoteTagDto();
        NoteTagDto olderNoteTagDto = new NoteTagDto();
        when(noteTagRepository.findAllByNotebookIdAndPassiveIdIsNullOrderByCreatedDateDesc(NOTEBOOK_ID)).thenReturn(List.of(newerNoteTag, olderNoteTag));
        when(noteTagDtoConverter.convert(newerNoteTag)).thenReturn(newerNoteTagDto);
        when(noteTagDtoConverter.convert(olderNoteTag)).thenReturn(olderNoteTagDto);

        List<NoteTagDto> result = noteTagRetrieveService.retrieveNotebookTags(NOTEBOOK_ID);

        assertThat(result).containsExactly(newerNoteTagDto, olderNoteTagDto);
    }
}
