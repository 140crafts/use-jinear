package co.jinear.core.service.task.comment;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.CommentDtoConverter;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.entity.task.Comment;
import co.jinear.core.repository.task.CommentRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.session.SessionClientNameService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CommentListingServiceTest extends BaseTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private CommentDtoConverter commentDtoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private SessionClientNameService sessionClientNameService;

    private CommentListingService commentListingService;

    @BeforeEach
    void setUp() {
        commentListingService = new CommentListingService(commentRepository, commentDtoConverter, accountRetrieveService, sessionClientNameService);
    }

    @Test
    void should_retrieve_comment_page_of_25_and_anonymize_each_comment() {
        Comment comment = new Comment();
        CommentDto commentDto = new CommentDto();
        when(commentRepository.findAllByTaskIdOrderByCreatedDateAsc("task-1", PageRequest.of(3, 25))).thenReturn(new PageImpl<>(List.of(comment)));
        when(commentDtoConverter.convertAndAnonymize(comment, accountRetrieveService)).thenReturn(commentDto);

        Page<CommentDto> result = commentListingService.retrieveTaskComments("task-1", 3);

        assertThat(result.getContent()).containsExactly(commentDto);
    }

    @Test
    void should_set_the_client_name_of_the_comment_and_its_quote_but_not_of_a_deleted_comment() {
        Comment quote = buildComment("session-1");
        Comment comment = buildComment("session-2");
        comment.setQuote(quote);
        Comment deletedComment = buildComment("session-1");
        deletedComment.setPassiveId("passive-1");
        CommentDto commentDto = new CommentDto();
        commentDto.setQuote(new CommentDto());
        CommentDto deletedCommentDto = new CommentDto();
        when(commentRepository.findAllByTaskIdOrderByCreatedDateAsc("task-1", PageRequest.of(0, 25))).thenReturn(new PageImpl<>(List.of(comment, deletedComment)));
        when(sessionClientNameService.retrieveClientNamesOfConnectionSessions(List.of("session-2", "session-1", "session-1"))).thenReturn(Map.of("session-1", "Claude", "session-2", "ChatGPT"));
        when(commentDtoConverter.convertAndAnonymize(comment, accountRetrieveService)).thenReturn(commentDto);
        when(commentDtoConverter.convertAndAnonymize(deletedComment, accountRetrieveService)).thenReturn(deletedCommentDto);

        commentListingService.retrieveTaskComments("task-1", 0);

        assertThat(commentDto.getViaClientName()).isEqualTo("ChatGPT");
        assertThat(commentDto.getQuote().getViaClientName()).isEqualTo("Claude");
        assertThat(deletedCommentDto.getViaClientName()).isNull();
    }

    @Test
    void should_return_empty_page_when_task_has_no_comments() {
        when(commentRepository.findAllByTaskIdOrderByCreatedDateAsc("task-1", PageRequest.of(0, 25))).thenReturn(Page.empty());

        Page<CommentDto> result = commentListingService.retrieveTaskComments("task-1", 0);

        assertThat(result.getContent()).isEmpty();
    }

    private Comment buildComment(String ownerSessionId) {
        Comment comment = new Comment();
        comment.setOwnerSessionId(ownerSessionId);
        return comment;
    }
}
