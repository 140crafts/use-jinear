package co.jinear.core.repository.notetag;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.note.NoteTagAssignment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/note_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/note_jpa_revert.sql")
class NoteTagAssignmentRepositoryTest extends BaseJpaTest {

    private static final String PASSIVE_ID = "jpa-passive-new";

    @Autowired
    private NoteTagAssignmentRepository noteTagAssignmentRepository;

    @Test
    void should_retrieve_active_assignments_of_a_note() {
        List<NoteTagAssignment> assignments = noteTagAssignmentRepository.findAllByNoteIdAndPassiveIdIsNull("jpa-note-a");

        assertThat(assignments)
                .extracting(NoteTagAssignment::getNoteTagAssignmentId)
                .containsExactlyInAnyOrder("jpa-assignment-a-urgent", "jpa-assignment-a-later");
    }

    @Test
    void should_find_the_active_assignment_of_a_tag_on_a_note() {
        Optional<NoteTagAssignment> assignment = noteTagAssignmentRepository.findFirstByNoteIdAndNoteTagIdAndPassiveIdIsNull("jpa-note-a", "jpa-note-tag-urgent");

        assertThat(assignment).map(NoteTagAssignment::getNoteTagAssignmentId).contains("jpa-assignment-a-urgent");
    }

    @Test
    void should_tell_whether_tag_is_actively_assigned_to_a_note() {
        boolean assigned = noteTagAssignmentRepository.existsByNoteIdAndNoteTagIdAndPassiveIdIsNull("jpa-note-b", "jpa-note-tag-urgent");
        boolean notAssigned = noteTagAssignmentRepository.existsByNoteIdAndNoteTagIdAndPassiveIdIsNull("jpa-note-b", "jpa-note-tag-later");

        assertThat(assigned).isTrue();
        assertThat(notAssigned).isFalse();
    }

    @Test
    void should_passivize_every_active_assignment_of_a_note_only() {
        noteTagAssignmentRepository.passivizeAllByNoteId("jpa-note-a", PASSIVE_ID);

        assertThat(passiveIdOf("jpa-assignment-a-urgent")).isEqualTo(PASSIVE_ID);
        assertThat(passiveIdOf("jpa-assignment-a-later")).isEqualTo(PASSIVE_ID);
        assertThat(passiveIdOf("jpa-assignment-a-old")).isEqualTo("jpa-passive-old");
        assertThat(passiveIdOf("jpa-assignment-b-urgent")).isNull();
    }

    @Test
    void should_passivize_every_active_assignment_of_a_tag_only() {
        noteTagAssignmentRepository.passivizeAllByNoteTagId("jpa-note-tag-urgent", PASSIVE_ID);

        assertThat(passiveIdOf("jpa-assignment-a-urgent")).isEqualTo(PASSIVE_ID);
        assertThat(passiveIdOf("jpa-assignment-b-urgent")).isEqualTo(PASSIVE_ID);
        assertThat(passiveIdOf("jpa-assignment-a-old")).isEqualTo("jpa-passive-old");
        assertThat(passiveIdOf("jpa-assignment-a-later")).isNull();
    }

    @Test
    void should_passivize_every_active_assignment_on_notes_of_a_notebook_only() {
        noteTagAssignmentRepository.passivizeAllByNotebookId("jpa-notebook-public", PASSIVE_ID);

        assertThat(passiveIdOf("jpa-assignment-a-urgent")).isEqualTo(PASSIVE_ID);
        assertThat(passiveIdOf("jpa-assignment-a-later")).isEqualTo(PASSIVE_ID);
        assertThat(passiveIdOf("jpa-assignment-b-urgent")).isEqualTo(PASSIVE_ID);
        assertThat(passiveIdOf("jpa-assignment-a-old")).isEqualTo("jpa-passive-old");
        assertThat(passiveIdOf("jpa-assignment-c-private")).isNull();
    }

    private String passiveIdOf(String noteTagAssignmentId) {
        NoteTagAssignment assignment = testEntityManager.find(NoteTagAssignment.class, noteTagAssignmentId);
        return assignment.getPassiveId();
    }
}
