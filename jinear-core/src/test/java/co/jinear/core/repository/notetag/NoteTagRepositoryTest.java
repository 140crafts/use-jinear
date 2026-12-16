package co.jinear.core.repository.notetag;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.note.NoteTag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/note_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/note_jpa_revert.sql")
class NoteTagRepositoryTest extends BaseJpaTest {

    private static final String PUBLIC_NOTEBOOK_ID = "jpa-notebook-public";

    @Autowired
    private NoteTagRepository noteTagRepository;

    @Test
    void should_not_find_deleted_note_tag() {
        Optional<NoteTag> active = noteTagRepository.findByNoteTagIdAndPassiveIdIsNull("jpa-note-tag-urgent");
        Optional<NoteTag> deleted = noteTagRepository.findByNoteTagIdAndPassiveIdIsNull("jpa-note-tag-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_tell_whether_tag_is_active_in_the_notebook() {
        boolean inNotebook = noteTagRepository.existsByNoteTagIdAndNotebookIdAndPassiveIdIsNull("jpa-note-tag-urgent", PUBLIC_NOTEBOOK_ID);
        boolean inOtherNotebook = noteTagRepository.existsByNoteTagIdAndNotebookIdAndPassiveIdIsNull("jpa-note-tag-urgent", "jpa-notebook-private");
        boolean deleted = noteTagRepository.existsByNoteTagIdAndNotebookIdAndPassiveIdIsNull("jpa-note-tag-deleted", PUBLIC_NOTEBOOK_ID);

        assertThat(inNotebook).isTrue();
        assertThat(inOtherNotebook).isFalse();
        assertThat(deleted).isFalse();
    }

    @Test
    void should_retrieve_active_notebook_tags_newest_first() {
        List<NoteTag> noteTags = noteTagRepository.findAllByNotebookIdAndPassiveIdIsNullOrderByCreatedDateDesc(PUBLIC_NOTEBOOK_ID);

        assertThat(noteTags)
                .extracting(NoteTag::getNoteTagId)
                .containsExactly("jpa-note-tag-later", "jpa-note-tag-urgent");
    }

    @Test
    void should_passivize_every_active_tag_of_the_notebook_only() {
        noteTagRepository.passivizeAllByNotebookId(PUBLIC_NOTEBOOK_ID, "jpa-passive-notebook");

        NoteTag urgent = testEntityManager.find(NoteTag.class, "jpa-note-tag-urgent");
        NoteTag later = testEntityManager.find(NoteTag.class, "jpa-note-tag-later");
        NoteTag deleted = testEntityManager.find(NoteTag.class, "jpa-note-tag-deleted");
        NoteTag otherNotebookTag = testEntityManager.find(NoteTag.class, "jpa-note-tag-private");
        assertThat(urgent.getPassiveId()).isEqualTo("jpa-passive-notebook");
        assertThat(later.getPassiveId()).isEqualTo("jpa-passive-notebook");
        assertThat(deleted.getPassiveId()).isEqualTo("jpa-passive");
        assertThat(otherNotebookTag.getPassiveId()).isNull();
    }
}
