package co.jinear.core.repository.note;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.model.entity.note.NoteTagAssignment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/note_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/note_jpa_revert.sql")
class NoteRepositoryTest extends BaseJpaTest {

    private static final String PUBLIC_NOTEBOOK_ID = "jpa-notebook-public";

    @Autowired
    private NoteRepository noteRepository;

    @Test
    void should_not_find_deleted_note() {
        Optional<Note> active = noteRepository.findByNoteIdAndPassiveIdIsNull("jpa-note-a");
        Optional<Note> deleted = noteRepository.findByNoteIdAndPassiveIdIsNull("jpa-note-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_tell_whether_note_is_active_in_the_notebook() {
        boolean inNotebook = noteRepository.existsByNoteIdAndNotebookIdAndPassiveIdIsNull("jpa-note-a", PUBLIC_NOTEBOOK_ID);
        boolean inOtherNotebook = noteRepository.existsByNoteIdAndNotebookIdAndPassiveIdIsNull("jpa-note-a", "jpa-notebook-private");
        boolean deleted = noteRepository.existsByNoteIdAndNotebookIdAndPassiveIdIsNull("jpa-note-deleted", PUBLIC_NOTEBOOK_ID);

        assertThat(inNotebook).isTrue();
        assertThat(inOtherNotebook).isFalse();
        assertThat(deleted).isFalse();
    }

    @Test
    void should_retrieve_active_children_of_a_note() {
        List<Note> children = noteRepository.findAllByParentNoteIdAndPassiveIdIsNull("jpa-note-a");

        assertThat(children)
                .extracting(Note::getNoteId)
                .containsExactly("jpa-note-b");
    }

    @Test
    void should_retrieve_active_notes_by_ids_with_their_active_tag_assignments() {
        List<Note> notes = noteRepository.findAllByNoteIdInAndPassiveIdIsNull(List.of("jpa-note-a", "jpa-note-b", "jpa-note-deleted"));

        assertThat(notes)
                .extracting(Note::getNoteId)
                .containsExactlyInAnyOrder("jpa-note-a", "jpa-note-b");
        Note noteA = notes.stream()
                .filter(note -> "jpa-note-a".equals(note.getNoteId()))
                .findFirst()
                .orElseThrow();
        assertThat(noteA.getNoteTagAssignments())
                .extracting(NoteTagAssignment::getNoteTagAssignmentId)
                .containsExactlyInAnyOrder("jpa-assignment-a-urgent", "jpa-assignment-a-later");
    }

    @Test
    void should_passivize_every_active_note_of_the_notebook_only() {
        noteRepository.passivizeAllByNotebookId(PUBLIC_NOTEBOOK_ID, "jpa-passive-notebook");

        Note noteA = testEntityManager.find(Note.class, "jpa-note-a");
        Note noteB = testEntityManager.find(Note.class, "jpa-note-b");
        Note deletedNote = testEntityManager.find(Note.class, "jpa-note-deleted");
        Note otherNotebookNote = testEntityManager.find(Note.class, "jpa-note-c");
        assertThat(noteA.getPassiveId()).isEqualTo("jpa-passive-notebook");
        assertThat(noteB.getPassiveId()).isEqualTo("jpa-passive-notebook");
        assertThat(deletedNote.getPassiveId()).isEqualTo("jpa-passive");
        assertThat(otherNotebookNote.getPassiveId()).isNull();
    }
}
