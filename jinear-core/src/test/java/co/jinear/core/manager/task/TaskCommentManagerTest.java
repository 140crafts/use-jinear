package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.InitializeTaskCommentVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.PaginatedTaskCommentResponse;
import co.jinear.core.model.response.task.TaskCommentResponse;
import co.jinear.core.model.vo.task.InitializeTaskCommentVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.mention.TaskMentionService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.comment.CommentListingService;
import co.jinear.core.service.task.comment.CommentOperationService;
import co.jinear.core.service.task.comment.CommentRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskCommentManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String OTHER_TASK_ID = "task-2";
    private static final String QUOTE_COMMENT_ID = "comment-1";

    @Mock
    private TaskMentionService taskMentionService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private CommentOperationService commentOperationService;
    @Mock
    private CommentRetrieveService commentRetrieveService;
    @Mock
    private CommentListingService commentListingService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private InitializeTaskCommentVoConverter initializeTaskCommentVoConverter;
    @Mock
    private PassiveService passiveService;

    private TaskCommentManager taskCommentManager;

    @BeforeEach
    void setUp() {
        taskCommentManager = new TaskCommentManager(
                sessionInfoService,
                commentOperationService,
                commentRetrieveService,
                commentListingService,
                taskAccessValidator,
                taskRetrieveService,
                taskActivityService,
                initializeTaskCommentVoConverter,
                passiveService,
                taskMentionService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_initialize_comment_and_write_activity_when_comment_has_no_quote() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = new TaskDto();
        InitializeTaskCommentRequest request = request(null);
        InitializeTaskCommentVo initializeTaskCommentVo = new InitializeTaskCommentVo();
        CommentDto commentDto = new CommentDto();
        commentDto.setCommentId("comment-new");
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(initializeTaskCommentVoConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(initializeTaskCommentVo);
        when(commentOperationService.initializeTaskComment(initializeTaskCommentVo)).thenReturn(commentDto);

        TaskCommentResponse response = taskCommentManager.initializeComment(request);

        assertThat(response.getCommentDto()).isSameAs(commentDto);
        Mockito.verify(taskMentionService).saveAndNotifyMentionsOfNewComment(ACCOUNT_ID, SESSION_ID, commentDto, taskDto);
        verifyNoInteractions(commentRetrieveService);
        InOrder inOrder = Mockito.inOrder(taskRetrieveService, taskAccessValidator, initializeTaskCommentVoConverter, commentOperationService, taskActivityService);
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(initializeTaskCommentVoConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(commentOperationService).initializeTaskComment(initializeTaskCommentVo);
        inOrder.verify(taskActivityService).initializeNewCommentActivity(ACCOUNT_ID, SESSION_ID, "comment-new", taskDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_accept_reply_to_comment_on_same_task() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        InitializeTaskCommentRequest request = request(QUOTE_COMMENT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(new TaskDto());
        when(commentRetrieveService.retrieveComment(QUOTE_COMMENT_ID)).thenReturn(comment(TASK_ID));
        when(commentOperationService.initializeTaskComment(Mockito.any())).thenReturn(new CommentDto());

        taskCommentManager.initializeComment(request);

        Mockito.verify(commentOperationService).initializeTaskComment(Mockito.any());
    }

    @Test
    void should_throw_exception_when_replying_to_comment_on_another_task() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        InitializeTaskCommentRequest request = request(QUOTE_COMMENT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(new TaskDto());
        when(commentRetrieveService.retrieveComment(QUOTE_COMMENT_ID)).thenReturn(comment(OTHER_TASK_ID));

        assertThatThrownBy(() -> taskCommentManager.initializeComment(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.comment.quote-comment-different-task");

        verifyNoInteractions(commentOperationService, taskActivityService);
    }

    @Test
    void should_throw_exception_when_quoted_comment_does_not_exist() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        InitializeTaskCommentRequest request = request("missing");
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(new TaskDto());
        when(commentRetrieveService.retrieveComment("missing")).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskCommentManager.initializeComment(request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(commentOperationService);
    }

    @Test
    void should_throw_exception_when_commenting_without_task_access() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        InitializeTaskCommentRequest request = request(null);
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskCommentManager.initializeComment(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(commentOperationService, taskActivityService);
    }

    @Test
    void should_delete_comment_assign_ownership_and_initialize_activity_when_account_owns_comment() {
        CommentDto commentDto = new CommentDto();
        commentDto.setCommentId(QUOTE_COMMENT_ID);
        commentDto.setTaskId(TASK_ID);
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(commentRetrieveService.checkCommentOwnership(QUOTE_COMMENT_ID, ACCOUNT_ID)).thenReturn(true);
        when(commentRetrieveService.retrieveComment(QUOTE_COMMENT_ID)).thenReturn(commentDto);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(commentOperationService.deleteComment(QUOTE_COMMENT_ID)).thenReturn("passive-1");

        BaseResponse response = taskCommentManager.deleteComment(QUOTE_COMMENT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(commentRetrieveService, taskRetrieveService, commentOperationService, passiveService, taskActivityService);
        inOrder.verify(commentRetrieveService).checkCommentOwnership(QUOTE_COMMENT_ID, ACCOUNT_ID);
        inOrder.verify(commentRetrieveService).retrieveComment(QUOTE_COMMENT_ID);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(commentOperationService).deleteComment(QUOTE_COMMENT_ID);
        inOrder.verify(passiveService).assignOwnership("passive-1", ACCOUNT_ID);
        inOrder.verify(taskActivityService).initializeTaskCommentDeletedActivity(ACCOUNT_ID, SESSION_ID, taskDto, QUOTE_COMMENT_ID);
    }

    @Test
    void should_throw_exception_when_deleting_comment_of_another_account() {
        when(commentRetrieveService.checkCommentOwnership(QUOTE_COMMENT_ID, ACCOUNT_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskCommentManager.deleteComment(QUOTE_COMMENT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(commentOperationService, passiveService, taskActivityService);
    }

    @Test
    void should_retrieve_comment_page_when_account_has_task_access() {
        TaskDto taskDto = new TaskDto();
        CommentDto commentDto = new CommentDto();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(commentListingService.retrieveTaskComments(TASK_ID, 1)).thenReturn(new PageImpl<>(List.of(commentDto)));

        PaginatedTaskCommentResponse response = taskCommentManager.retrieveTaskComments(TASK_ID, 1);

        assertThat(response.getCommentsPage().getContent()).containsExactly(commentDto);
        InOrder inOrder = Mockito.inOrder(taskRetrieveService, taskAccessValidator, commentListingService);
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(commentListingService).retrieveTaskComments(TASK_ID, 1);
    }

    @Test
    void should_throw_exception_when_listing_comments_without_task_access() {
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskCommentManager.retrieveTaskComments(TASK_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(commentListingService);
    }

    private InitializeTaskCommentRequest request(String quoteCommentId) {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setQuoteCommentId(quoteCommentId);
        request.setComment("Reply");
        return request;
    }

    private CommentDto comment(String taskId) {
        CommentDto commentDto = new CommentDto();
        commentDto.setTaskId(taskId);
        return commentDto;
    }
}
