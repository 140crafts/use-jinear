package co.jinear.core.service.task.comment;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.CommentDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.entity.task.Comment;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.vo.richtext.InitializeRichTextVo;
import co.jinear.core.model.vo.task.InitializeTaskCommentVo;
import co.jinear.core.repository.task.CommentRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.richtext.RichTextInitializeService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class CommentOperationServiceTest extends BaseTest {

    private static final String COMMENT_ID = "comment-1";

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private RichTextInitializeService richTextInitializeService;
    @Mock
    private CommentDtoConverter commentDtoConverter;
    @Mock
    private CommentRetrieveService commentRetrieveService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;

    private CommentOperationService commentOperationService;

    @BeforeEach
    void setUp() {
        commentOperationService = new CommentOperationService(
                commentRepository,
                richTextInitializeService,
                commentDtoConverter,
                commentRetrieveService,
                passiveService,
                accountRetrieveService,
                taskFtsRefreshService
        );
    }

    @Test
    void should_create_rich_text_save_comment_link_rich_text_and_mark_search_index_dirty() {
        InitializeTaskCommentVo vo = new InitializeTaskCommentVo();
        vo.setTaskId("task-1");
        vo.setOwnerId("owner-1");
        vo.setOwnerSessionId("session-1");
        vo.setComment("Hello");
        vo.setQuoteCommentId("comment-0");
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setRichTextId("rich-1");
        Comment saved = new Comment();
        saved.setCommentId(COMMENT_ID);
        CommentDto commentDto = new CommentDto();
        when(richTextInitializeService.initializeRichText(Mockito.any(InitializeRichTextVo.class))).thenReturn(richTextDto);
        when(commentRepository.save(Mockito.any(Comment.class))).thenReturn(saved);
        when(commentDtoConverter.convert(saved, accountRetrieveService)).thenReturn(commentDto);

        CommentDto result = commentOperationService.initializeTaskComment(vo);

        assertThat(result).isSameAs(commentDto);
        ArgumentCaptor<InitializeRichTextVo> richTextCaptor = ArgumentCaptor.forClass(InitializeRichTextVo.class);
        ArgumentCaptor<Comment> commentCaptor = ArgumentCaptor.forClass(Comment.class);
        InOrder inOrder = Mockito.inOrder(richTextInitializeService, commentRepository, taskFtsRefreshService);
        inOrder.verify(richTextInitializeService).initializeRichText(richTextCaptor.capture());
        inOrder.verify(commentRepository).save(commentCaptor.capture());
        inOrder.verify(richTextInitializeService).updateRelatedObjectId("rich-1", COMMENT_ID);
        inOrder.verify(taskFtsRefreshService).markDirty();
        assertThat(richTextCaptor.getValue().getValue()).isEqualTo("Hello");
        assertThat(richTextCaptor.getValue().getType()).isEqualTo(RichTextType.TASK_COMMENT);
        assertThat(commentCaptor.getValue().getTaskId()).isEqualTo("task-1");
        assertThat(commentCaptor.getValue().getOwnerId()).isEqualTo("owner-1");
        assertThat(commentCaptor.getValue().getOwnerSessionId()).isEqualTo("session-1");
        assertThat(commentCaptor.getValue().getQuoteCommentId()).isEqualTo("comment-0");
        assertThat(commentCaptor.getValue().getRichTextId()).isEqualTo("rich-1");
    }

    @Test
    void should_passivize_comment_and_mark_search_index_dirty_when_deleting() {
        Comment comment = new Comment();
        when(commentRetrieveService.retrieveEntity(COMMENT_ID)).thenReturn(comment);
        when(passiveService.createUserActionPassive()).thenReturn("passive-1");

        String result = commentOperationService.deleteComment(COMMENT_ID);

        assertThat(result).isEqualTo("passive-1");
        assertThat(comment.getPassiveId()).isEqualTo("passive-1");
        Mockito.verify(commentRepository).save(comment);
        Mockito.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_not_save_when_comment_to_delete_is_not_found() {
        when(commentRetrieveService.retrieveEntity(COMMENT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> commentOperationService.deleteComment(COMMENT_ID))
                .isInstanceOf(NotFoundException.class);

        Mockito.verifyNoInteractions(commentRepository, passiveService, taskFtsRefreshService);
    }
}
