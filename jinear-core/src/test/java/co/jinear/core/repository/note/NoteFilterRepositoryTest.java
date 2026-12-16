package co.jinear.core.repository.note;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.model.vo.note.NoteFilterVo;
import co.jinear.core.repository.criteriabuilder.NoteFilterCriteriaBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import({NoteFilterRepository.class, NoteFilterCriteriaBuilder.class})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/note_filter_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/note_filter_repository_revert.sql")
class NoteFilterRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-nf-workspace";
    private static final String OTHER_WORKSPACE_ID = "jpa-nf-workspace-two";
    private static final String NOTEBOOK_ONE_ID = "jpa-nf-notebook-one";
    private static final String OWNER_ID = "jpa-nf-owner";
    private static final String OTHER_OWNER_ID = "jpa-nf-other-owner";

    @Autowired
    private NoteFilterRepository noteFilterRepository;

    @Test
    void should_return_active_notes_of_the_workspace_by_last_edit_date_with_creation_date_fallback() {
        NoteFilterVo noteFilterVo = buildFilter();

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-first", "jpa-nf-note-second", "jpa-nf-note-without-notebook", "jpa-nf-note-third");
        assertThat(page.getTotalElements()).isEqualTo(4L);
    }

    @Test
    void should_return_notes_of_every_workspace_when_no_workspace_is_given() {
        NoteFilterVo noteFilterVo = new NoteFilterVo();

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).contains("jpa-nf-note-other-workspace", "jpa-nf-note-first");
        assertThat(noteIds(page)).doesNotContain("jpa-nf-note-deleted");
    }

    @Test
    void should_return_notes_of_the_other_workspace_only_for_that_workspace() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setWorkspaceId(OTHER_WORKSPACE_ID);

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-other-workspace");
    }

    @Test
    void should_filter_by_notebook() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setNotebookId(NOTEBOOK_ONE_ID);

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-first", "jpa-nf-note-second");
    }

    @Test
    void should_filter_notes_without_notebook() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setNotebookIdIsNull(true);

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-without-notebook");
    }

    @Test
    void should_filter_by_parent_note() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setParentNoteId("jpa-nf-note-first");

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-second");
    }

    @Test
    void should_filter_root_notes() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setParentNoteIdIsNull(true);

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-first", "jpa-nf-note-without-notebook", "jpa-nf-note-third");
    }

    @Test
    void should_filter_by_note_id() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setNoteId("jpa-nf-note-third");

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-third");
    }

    @Test
    void should_return_no_note_when_the_note_id_is_deleted() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setNoteId("jpa-nf-note-deleted");

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void should_filter_by_owner() {
        NoteFilterVo ownerFilter = buildFilter();
        ownerFilter.setOwnerId(OWNER_ID);
        NoteFilterVo otherOwnerFilter = buildFilter();
        otherOwnerFilter.setOwnerId(OTHER_OWNER_ID);

        Page<Note> ownerPage = noteFilterRepository.filter(ownerFilter);
        Page<Note> otherOwnerPage = noteFilterRepository.filter(otherOwnerFilter);

        assertThat(noteIds(ownerPage)).containsExactly("jpa-nf-note-first", "jpa-nf-note-second", "jpa-nf-note-without-notebook");
        assertThat(noteIds(otherOwnerPage)).containsExactly("jpa-nf-note-third");
    }

    @Test
    void should_combine_filters() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setNotebookId(NOTEBOOK_ONE_ID);
        noteFilterVo.setParentNoteIdIsNull(true);
        noteFilterVo.setOwnerId(OWNER_ID);

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(noteIds(page)).containsExactly("jpa-nf-note-first");
    }

    @Test
    void should_return_an_empty_page_with_the_total_when_the_page_is_past_the_last_result() {
        NoteFilterVo noteFilterVo = buildFilter();
        noteFilterVo.setPage(1);

        Page<Note> page = noteFilterRepository.filter(noteFilterVo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(4L);
    }

    private NoteFilterVo buildFilter() {
        NoteFilterVo noteFilterVo = new NoteFilterVo();
        noteFilterVo.setWorkspaceId(WORKSPACE_ID);
        return noteFilterVo;
    }

    private List<String> noteIds(Page<Note> page) {
        return page.getContent()
                .stream()
                .map(Note::getNoteId)
                .toList();
    }
}
