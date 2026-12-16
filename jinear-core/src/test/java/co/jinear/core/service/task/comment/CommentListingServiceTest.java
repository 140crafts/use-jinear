package co.jinear.core.service.task.comment;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.CommentDtoConverter;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.entity.task.Comment;
import co.jinear.core.repository.task.CommentRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CommentListingServiceTest extends BaseTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private CommentDtoConverter commentDtoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private CommentListingService commentListingService;

    @BeforeEach
    void setUp() {
        commentListingService = new CommentListingService(commentRepository, commentDtoConverter, accountRetrieveService);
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
    void should_return_empty_page_when_task_has_no_comments() {
        when(commentRepository.findAllByTaskIdOrderByCreatedDateAsc("task-1", PageRequest.of(0, 25))).thenReturn(Page.empty());

        Page<CommentDto> result = commentListingService.retrieveTaskComments("task-1", 0);

        assertThat(result.getContent()).isEmpty();
    }
}
