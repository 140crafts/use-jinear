package co.jinear.core.service.task.comment;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.CommentDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.entity.task.Comment;
import co.jinear.core.repository.task.CommentRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class CommentRetrieveServiceTest extends BaseTest {

    private static final String COMMENT_ID = "comment-1";
    private static final String OWNER_ID = "owner-1";

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private CommentDtoConverter commentDtoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private CommentRetrieveService commentRetrieveService;

    @BeforeEach
    void setUp() {
        commentRetrieveService = new CommentRetrieveService(commentRepository, commentDtoConverter, accountRetrieveService);
    }

    @Test
    void should_retrieve_active_comment_entity() {
        Comment comment = new Comment();
        when(commentRepository.findByCommentIdAndPassiveIdIsNull(COMMENT_ID)).thenReturn(Optional.of(comment));

        Comment result = commentRetrieveService.retrieveEntity(COMMENT_ID);

        assertThat(result).isSameAs(comment);
    }

    @Test
    void should_throw_exception_when_comment_entity_is_not_found() {
        when(commentRepository.findByCommentIdAndPassiveIdIsNull(COMMENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentRetrieveService.retrieveEntity(COMMENT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_comment_as_dto_with_account_retrieve_service() {
        Comment comment = new Comment();
        CommentDto commentDto = new CommentDto();
        when(commentRepository.findByCommentIdAndPassiveIdIsNull(COMMENT_ID)).thenReturn(Optional.of(comment));
        when(commentDtoConverter.convert(comment, accountRetrieveService)).thenReturn(commentDto);

        CommentDto result = commentRetrieveService.retrieveComment(COMMENT_ID);

        assertThat(result).isSameAs(commentDto);
    }

    @Test
    void should_throw_exception_when_comment_is_not_found() {
        when(commentRepository.findByCommentIdAndPassiveIdIsNull(COMMENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentRetrieveService.retrieveComment(COMMENT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_true_when_owner_has_active_comment() {
        when(commentRepository.countAllByCommentIdAndOwnerIdAndPassiveIdIsNull(COMMENT_ID, OWNER_ID)).thenReturn(1L);

        boolean result = commentRetrieveService.checkCommentOwnership(COMMENT_ID, OWNER_ID);

        assertThat(result).isTrue();
    }

    @Test
    void should_return_false_when_account_is_not_owner_of_comment() {
        when(commentRepository.countAllByCommentIdAndOwnerIdAndPassiveIdIsNull(COMMENT_ID, OWNER_ID)).thenReturn(0L);

        boolean result = commentRetrieveService.checkCommentOwnership(COMMENT_ID, OWNER_ID);

        assertThat(result).isFalse();
    }
}
