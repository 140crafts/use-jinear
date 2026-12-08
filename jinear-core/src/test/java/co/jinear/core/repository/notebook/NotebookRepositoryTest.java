package co.jinear.core.repository.notebook;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.note.Notebook;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/notebook_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/notebook_jpa_revert.sql")
class NotebookRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-workspace";

    @Autowired
    private NotebookRepository notebookRepository;

    @Test
    void should_find_active_notebook_with_its_visibility() {
        Optional<Notebook> shared = notebookRepository.findByNotebookIdAndPassiveIdIsNull("jpa-notebook-shared");

        assertThat(shared).isPresent();
        assertThat(shared.get().getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
    }

    @Test
    void should_not_find_deleted_notebook() {
        Optional<Notebook> deleted = notebookRepository.findByNotebookIdAndPassiveIdIsNull("jpa-notebook-deleted");

        assertThat(deleted).isEmpty();
    }

    @Test
    void should_tell_whether_notebook_is_active_in_the_workspace() {
        boolean inWorkspace = notebookRepository.existsByNotebookIdAndWorkspaceIdAndPassiveIdIsNull("jpa-notebook-public", WORKSPACE_ID);
        boolean inOtherWorkspace = notebookRepository.existsByNotebookIdAndWorkspaceIdAndPassiveIdIsNull("jpa-notebook-other-workspace", WORKSPACE_ID);
        boolean deleted = notebookRepository.existsByNotebookIdAndWorkspaceIdAndPassiveIdIsNull("jpa-notebook-deleted", WORKSPACE_ID);

        assertThat(inWorkspace).isTrue();
        assertThat(inOtherWorkspace).isFalse();
        assertThat(deleted).isFalse();
    }

    @Test
    void should_retrieve_active_workspace_notebooks_newest_first_in_pages() {
        Page<Notebook> firstPage = notebookRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PageRequest.of(0, 2));
        Page<Notebook> lastPage = notebookRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PageRequest.of(2, 2));

        assertThat(firstPage.getContent())
                .extracting(Notebook::getNotebookId)
                .containsExactly("jpa-notebook-member-own", "jpa-notebook-shared-left");
        assertThat(firstPage.getTotalElements()).isEqualTo(5L);
        assertThat(lastPage.getContent())
                .extracting(Notebook::getNotebookId)
                .containsExactly("jpa-notebook-public");
    }

    @Test
    void should_retrieve_notebooks_a_member_owns_sees_publicly_or_has_an_active_membership_in() {
        Page<Notebook> accessible = notebookRepository.findAccessibleNotebooks(WORKSPACE_ID, "jpa-account-member", NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE, PageRequest.of(0, 10));

        assertThat(accessible.getContent())
                .extracting(Notebook::getNotebookId)
                .containsExactly("jpa-notebook-member-own", "jpa-notebook-shared", "jpa-notebook-public");
        assertThat(accessible.getTotalElements()).isEqualTo(3L);
    }

    @Test
    void should_retrieve_every_active_notebook_the_owner_owns_or_sees_publicly() {
        Page<Notebook> accessible = notebookRepository.findAccessibleNotebooks(WORKSPACE_ID, "jpa-account-owner", NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE, PageRequest.of(0, 10));

        assertThat(accessible.getContent())
                .extracting(Notebook::getNotebookId)
                .containsExactly("jpa-notebook-shared-left", "jpa-notebook-shared", "jpa-notebook-private", "jpa-notebook-public");
    }

    @Test
    void should_retrieve_only_public_notebooks_for_an_account_without_ownership_or_membership() {
        Page<Notebook> accessible = notebookRepository.findAccessibleNotebooks(WORKSPACE_ID, "jpa-account-stranger", NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE, PageRequest.of(0, 10));

        assertThat(accessible.getContent())
                .extracting(Notebook::getNotebookId)
                .containsExactly("jpa-notebook-public");
    }
}
