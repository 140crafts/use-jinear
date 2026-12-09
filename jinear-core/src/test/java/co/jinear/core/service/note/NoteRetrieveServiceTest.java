package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.note.NotePathDto;
import co.jinear.core.model.dto.note.NotePathItemDto;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.repository.note.NoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteRetrieveServiceTest extends BaseTest {

    private static final String NOTE_ID = "note-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String TASK_ID = "task-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final int TASK_LINK_CANDIDATE_LIMIT = 100;

    @Mock
    private NoteRepository noteRepository;
    @Mock
    private NoteDtoConverter noteDtoConverter;

    private NoteRetrieveService noteRetrieveService;

    @BeforeEach
    void setUp() {
        noteRetrieveService = new NoteRetrieveService(
                noteRepository,
                noteDtoConverter
        );
    }

    @Test
    void should_retrieve_active_note() {
        Note note = buildNote(NOTE_ID);
        NoteDto noteDto = buildNoteDto(NOTE_ID);
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.of(note));
        when(noteDtoConverter.convert(note)).thenReturn(noteDto);

        NoteDto result = noteRetrieveService.retrieve(NOTE_ID);

        assertThat(result).isSameAs(noteDto);
    }

    @Test
    void should_throw_exception_when_note_does_not_exist() {
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteRetrieveService.retrieve(NOTE_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(noteDtoConverter);
    }

    @Test
    void should_retrieve_optional_active_note() {
        Note note = buildNote(NOTE_ID);
        NoteDto noteDto = buildNoteDto(NOTE_ID);
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.of(note));
        when(noteDtoConverter.convert(note)).thenReturn(noteDto);

        Optional<NoteDto> result = noteRetrieveService.retrieveOptional(NOTE_ID);

        assertThat(result).containsSame(noteDto);
    }

    @Test
    void should_return_empty_optional_when_note_does_not_exist() {
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.empty());

        Optional<NoteDto> result = noteRetrieveService.retrieveOptional(NOTE_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(noteDtoConverter);
    }

    @Test
    void should_retrieve_active_note_entity() {
        Note note = buildNote(NOTE_ID);
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.of(note));

        Note result = noteRetrieveService.retrieveEntity(NOTE_ID);

        assertThat(result).isSameAs(note);
    }

    @Test
    void should_throw_exception_when_note_entity_does_not_exist() {
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteRetrieveService.retrieveEntity(NOTE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_list_without_a_query_when_no_note_id_is_given() {
        List<NoteDto> result = noteRetrieveService.retrieveAll(List.of());

        assertThat(result).isEmpty();
        verifyNoInteractions(noteRepository, noteDtoConverter);
    }

    @Test
    void should_retrieve_all_active_notes_by_id() {
        Note firstNote = buildNote("note-a");
        Note secondNote = buildNote("note-b");
        NoteDto firstNoteDto = buildNoteDto("note-a");
        NoteDto secondNoteDto = buildNoteDto("note-b");
        when(noteRepository.findAllByNoteIdInAndPassiveIdIsNull(List.of("note-a", "note-b"))).thenReturn(List.of(firstNote, secondNote));
        when(noteDtoConverter.convert(firstNote)).thenReturn(firstNoteDto);
        when(noteDtoConverter.convert(secondNote)).thenReturn(secondNoteDto);

        List<NoteDto> result = noteRetrieveService.retrieveAll(List.of("note-a", "note-b"));

        assertThat(result).containsExactly(firstNoteDto, secondNoteDto);
    }

    @Test
    void should_return_notes_linking_task_in_the_order_of_the_link_query() {
        Note firstNote = buildNote("note-a");
        Note secondNote = buildNote("note-b");
        Note thirdNote = buildNote("note-c");
        NoteDto firstNoteDto = buildNoteDto("note-a");
        NoteDto secondNoteDto = buildNoteDto("note-b");
        NoteDto thirdNoteDto = buildNoteDto("note-c");
        List<String> linkingNoteIds = List.of("note-c", "note-a", "note-b");
        when(noteRepository.findNoteIdsLinkingTask(TASK_ID, WORKSPACE_ID, TASK_LINK_CANDIDATE_LIMIT)).thenReturn(linkingNoteIds);
        when(noteRepository.findAllByNoteIdInAndPassiveIdIsNull(linkingNoteIds)).thenReturn(List.of(firstNote, secondNote, thirdNote));
        when(noteDtoConverter.convert(firstNote)).thenReturn(firstNoteDto);
        when(noteDtoConverter.convert(secondNote)).thenReturn(secondNoteDto);
        when(noteDtoConverter.convert(thirdNote)).thenReturn(thirdNoteDto);

        List<NoteDto> result = noteRetrieveService.retrieveAllLinkingTask(TASK_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(thirdNoteDto, firstNoteDto, secondNoteDto);
    }

    @Test
    void should_return_no_note_when_nothing_links_the_task() {
        when(noteRepository.findNoteIdsLinkingTask(TASK_ID, WORKSPACE_ID, TASK_LINK_CANDIDATE_LIMIT)).thenReturn(List.of());

        List<NoteDto> result = noteRetrieveService.retrieveAllLinkingTask(TASK_ID, WORKSPACE_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(noteDtoConverter);
    }

    @Test
    void should_tell_whether_note_is_active_in_notebook() {
        when(noteRepository.existsByNoteIdAndNotebookIdAndPassiveIdIsNull(NOTE_ID, NOTEBOOK_ID)).thenReturn(true);

        boolean exists = noteRetrieveService.existsByNoteIdAndNotebookId(NOTE_ID, NOTEBOOK_ID);

        assertThat(exists).isTrue();
    }

    @Test
    void should_build_note_path_from_the_root_with_full_path_of_titles() {
        List<Object[]> pathRows = List.of(
                new Object[]{"note-root", null, "Roadmap"},
                new Object[]{"note-child", "note-root", "Milestones"},
                new Object[]{NOTE_ID, "note-child", "Q1"}
        );
        when(noteRepository.findNotePath(NOTE_ID)).thenReturn(pathRows);

        NotePathDto result = noteRetrieveService.retrieveNotePath(NOTE_ID);

        assertThat(result.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(result.getFullPath()).isEqualTo("Roadmap / Milestones / Q1");
        assertThat(result.getPath())
                .extracting(NotePathItemDto::getNoteId, NotePathItemDto::getParentNoteId, NotePathItemDto::getTitle)
                .containsExactly(
                        tuple("note-root", null, "Roadmap"),
                        tuple("note-child", "note-root", "Milestones"),
                        tuple(NOTE_ID, "note-child", "Q1")
                );
    }

    @Test
    void should_build_empty_path_when_note_is_not_found_by_the_path_query() {
        when(noteRepository.findNotePath(NOTE_ID)).thenReturn(List.of());

        NotePathDto result = noteRetrieveService.retrieveNotePath(NOTE_ID);

        assertThat(result.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(result.getPath()).isEmpty();
        assertThat(result.getFullPath()).isEmpty();
    }

    private Note buildNote(String noteId) {
        Note note = new Note();
        note.setNoteId(noteId);
        return note;
    }

    private NoteDto buildNoteDto(String noteId) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(noteId);
        return noteDto;
    }
}
