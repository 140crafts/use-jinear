package co.jinear.core.service.note.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.note.NoteTagAssignment;
import co.jinear.core.repository.notetag.NoteTagAssignmentRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteTagAssignmentOperationServiceTest extends BaseTest {

    private static final String NOTE_ID = "note-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String URGENT_TAG_ID = "note-tag-urgent";
    private static final String LATER_TAG_ID = "note-tag-later";
    private static final String BLOCKED_TAG_ID = "note-tag-blocked";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private NoteTagAssignmentRepository noteTagAssignmentRepository;
    @Mock
    private PassiveService passiveService;

    private NoteTagAssignmentOperationService noteTagAssignmentOperationService;

    @BeforeEach
    void setUp() {
        noteTagAssignmentOperationService = new NoteTagAssignmentOperationService(
                noteTagAssignmentRepository,
                passiveService
        );
    }

    @Test
    void should_save_new_assignment() {
        when(noteTagAssignmentRepository.existsByNoteIdAndNoteTagIdAndPassiveIdIsNull(NOTE_ID, URGENT_TAG_ID)).thenReturn(false);

        noteTagAssignmentOperationService.assign(NOTE_ID, URGENT_TAG_ID);

        ArgumentCaptor<NoteTagAssignment> assignmentCaptor = ArgumentCaptor.forClass(NoteTagAssignment.class);
        verify(noteTagAssignmentRepository).save(assignmentCaptor.capture());
        NoteTagAssignment assignment = assignmentCaptor.getValue();
        assertThat(assignment.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(assignment.getNoteTagId()).isEqualTo(URGENT_TAG_ID);
    }

    @Test
    void should_not_duplicate_an_existing_assignment() {
        when(noteTagAssignmentRepository.existsByNoteIdAndNoteTagIdAndPassiveIdIsNull(NOTE_ID, URGENT_TAG_ID)).thenReturn(true);

        noteTagAssignmentOperationService.assign(NOTE_ID, URGENT_TAG_ID);

        verify(noteTagAssignmentRepository, never()).save(any(NoteTagAssignment.class));
    }

    @Test
    void should_passivize_the_active_assignment_on_unassign() {
        NoteTagAssignment assignment = buildAssignment(URGENT_TAG_ID);
        when(noteTagAssignmentRepository.findFirstByNoteIdAndNoteTagIdAndPassiveIdIsNull(NOTE_ID, URGENT_TAG_ID)).thenReturn(Optional.of(assignment));

        noteTagAssignmentOperationService.unassign(NOTE_ID, URGENT_TAG_ID, PASSIVE_ID);

        assertThat(assignment.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(noteTagAssignmentRepository).save(assignment);
    }

    @Test
    void should_do_nothing_on_unassign_when_tag_is_not_assigned() {
        when(noteTagAssignmentRepository.findFirstByNoteIdAndNoteTagIdAndPassiveIdIsNull(NOTE_ID, URGENT_TAG_ID)).thenReturn(Optional.empty());

        noteTagAssignmentOperationService.unassign(NOTE_ID, URGENT_TAG_ID, PASSIVE_ID);

        verify(noteTagAssignmentRepository, never()).save(any(NoteTagAssignment.class));
    }

    @Test
    void should_remove_missing_tags_with_one_passive_and_assign_only_new_tags() {
        NoteTagAssignment urgentAssignment = buildAssignment(URGENT_TAG_ID);
        NoteTagAssignment laterAssignment = buildAssignment(LATER_TAG_ID);
        when(noteTagAssignmentRepository.findAllByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(List.of(urgentAssignment, laterAssignment));
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);
        when(noteTagAssignmentRepository.existsByNoteIdAndNoteTagIdAndPassiveIdIsNull(NOTE_ID, BLOCKED_TAG_ID)).thenReturn(false);

        String passiveId = noteTagAssignmentOperationService.updateAs(NOTE_ID, List.of(LATER_TAG_ID, BLOCKED_TAG_ID));

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(urgentAssignment.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(laterAssignment.getPassiveId()).isNull();
        ArgumentCaptor<NoteTagAssignment> assignmentCaptor = ArgumentCaptor.forClass(NoteTagAssignment.class);
        verify(noteTagAssignmentRepository, times(2)).save(assignmentCaptor.capture());
        List<NoteTagAssignment> savedAssignments = assignmentCaptor.getAllValues();
        assertThat(savedAssignments.getFirst()).isSameAs(urgentAssignment);
        assertThat(savedAssignments.getLast().getNoteTagId()).isEqualTo(BLOCKED_TAG_ID);
        assertThat(savedAssignments.getLast().getNoteId()).isEqualTo(NOTE_ID);
        verify(passiveService, times(1)).createUserActionPassive();
    }

    @Test
    void should_return_no_passive_when_no_assignment_is_removed() {
        NoteTagAssignment urgentAssignment = buildAssignment(URGENT_TAG_ID);
        when(noteTagAssignmentRepository.findAllByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(List.of(urgentAssignment));
        when(noteTagAssignmentRepository.existsByNoteIdAndNoteTagIdAndPassiveIdIsNull(NOTE_ID, LATER_TAG_ID)).thenReturn(false);

        String passiveId = noteTagAssignmentOperationService.updateAs(NOTE_ID, List.of(URGENT_TAG_ID, LATER_TAG_ID));

        assertThat(passiveId).isNull();
        assertThat(urgentAssignment.getPassiveId()).isNull();
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_change_nothing_when_the_same_tags_are_given() {
        NoteTagAssignment urgentAssignment = buildAssignment(URGENT_TAG_ID);
        when(noteTagAssignmentRepository.findAllByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(List.of(urgentAssignment));

        String passiveId = noteTagAssignmentOperationService.updateAs(NOTE_ID, List.of(URGENT_TAG_ID));

        assertThat(passiveId).isNull();
        verify(noteTagAssignmentRepository, never()).save(any(NoteTagAssignment.class));
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_passivize_every_assignment_of_a_note() {
        noteTagAssignmentOperationService.removeAllByNote(NOTE_ID, PASSIVE_ID);

        verify(noteTagAssignmentRepository).passivizeAllByNoteId(NOTE_ID, PASSIVE_ID);
    }

    @Test
    void should_passivize_every_assignment_of_a_tag() {
        noteTagAssignmentOperationService.removeAllByTag(URGENT_TAG_ID, PASSIVE_ID);

        verify(noteTagAssignmentRepository).passivizeAllByNoteTagId(URGENT_TAG_ID, PASSIVE_ID);
    }

    @Test
    void should_passivize_every_assignment_of_a_notebook() {
        noteTagAssignmentOperationService.removeAllByNotebook(NOTEBOOK_ID, PASSIVE_ID);

        verify(noteTagAssignmentRepository).passivizeAllByNotebookId(NOTEBOOK_ID, PASSIVE_ID);
    }

    private NoteTagAssignment buildAssignment(String noteTagId) {
        NoteTagAssignment assignment = new NoteTagAssignment();
        assignment.setNoteId(NOTE_ID);
        assignment.setNoteTagId(noteTagId);
        return assignment;
    }
}
