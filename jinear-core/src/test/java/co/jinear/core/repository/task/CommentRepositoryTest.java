package co.jinear.core.repository.task;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.Comment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_comment_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_comment_repository_revert.sql")
class CommentRepositoryTest extends BaseJpaTest {

    @Autowired
    private CommentRepository commentRepository;

    @Test
    void should_find_active_comment_and_skip_deleted_comment() {
        Optional<Comment> active = commentRepository.findByCommentIdAndPassiveIdIsNull("jpa-tcmr-first");
        Optional<Comment> deleted = commentRepository.findByCommentIdAndPassiveIdIsNull("jpa-tcmr-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_resolve_quote_of_comment() {
        Comment second = commentRepository.findById("jpa-tcmr-second").orElseThrow();

        assertThat(second.getQuote()).isNotNull();
        assertThat(second.getQuote().getCommentId()).isEqualTo("jpa-tcmr-first");
    }

    @Test
    void should_page_task_comments_oldest_first_including_deleted_comments() {
        Page<Comment> page = commentRepository.findAllByTaskIdOrderByCreatedDateAsc("jpa-tcmr-task", PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Comment::getCommentId).containsExactly("jpa-tcmr-first", "jpa-tcmr-second", "jpa-tcmr-deleted");
    }

    @Test
    void should_apply_page_size_and_offset_to_task_comments() {
        Page<Comment> page = commentRepository.findAllByTaskIdOrderByCreatedDateAsc("jpa-tcmr-task", PageRequest.of(1, 2));

        assertThat(page.getContent()).extracting(Comment::getCommentId).containsExactly("jpa-tcmr-deleted");
        assertThat(page.getTotalElements()).isEqualTo(3);
    }

    @Test
    void should_count_one_when_account_owns_active_comment() {
        long owned = commentRepository.countAllByCommentIdAndOwnerIdAndPassiveIdIsNull("jpa-tcmr-first", "jpa-tcmr-owner");
        long notOwned = commentRepository.countAllByCommentIdAndOwnerIdAndPassiveIdIsNull("jpa-tcmr-first", "jpa-tcmr-member");
        long deleted = commentRepository.countAllByCommentIdAndOwnerIdAndPassiveIdIsNull("jpa-tcmr-deleted", "jpa-tcmr-owner");

        assertThat(owned).isEqualTo(1);
        assertThat(notOwned).isZero();
        assertThat(deleted).isZero();
    }
}
