package co.jinear.core.service.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mention.MentionReachOutVoConverter;
import co.jinear.core.converter.richtext.RichTextMentionConverter;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.vo.mention.InitializeMentionVo;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.model.vo.mention.TaskMentionVo;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskMentionServiceTest extends BaseTest {

    private static final String ADA = "account-ada";
    private static final String BOB = "account-bob";
    private static final String CEM = "account-cem";
    private static final String SESSION_ID = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private RichTextRetrieveService richTextRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private MentionReachOutVoConverter mentionReachOutVoConverter;
    @Mock
    private MentionReachOutService mentionReachOutService;
    @Mock
    private MentionOperationService mentionOperationService;

    private TaskMentionService taskMentionService;

    @BeforeEach
    void setUp() {
        taskMentionService = new TaskMentionService(
                new RichTextMentionConverter(),
                richTextRetrieveService,
                taskAccessValidator,
                mentionReachOutVoConverter,
                mentionReachOutService,
                mentionOperationService
        );
    }

    @Test
    void should_notify_and_save_the_mention_of_a_new_task() {
        MentionReachOutVo mentionReachOutVo = new MentionReachOutVo();
        when(mentionReachOutVoConverter.mapTaskMention(any(TaskMentionVo.class))).thenReturn(mentionReachOutVo);
        TaskDto taskDto = buildTask(mentionOf(BOB));
        when(taskAccessValidator.hasTaskAccess(BOB, taskDto)).thenReturn(true);

        taskMentionService.saveAndNotifyMentionsOfNewTask(ADA, SESSION_ID, taskDto);

        InitializeMentionVo saved = captureSavedMention();
        verify(mentionReachOutService).notifyMentionedAccount(eq(BOB), eq(mentionReachOutVo));
        assertThat(saved.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(saved.getSourceType()).isEqualTo(MentionSourceType.TASK_DESCRIPTION);
        assertThat(saved.getSourceId()).isEqualTo(TASK_ID);
        assertThat(saved.getMentionedAccountId()).isEqualTo(BOB);
        assertThat(saved.getMentionedByAccountId()).isEqualTo(ADA);
        assertThat(saved.getMentionedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(saved.getNotificationState()).isEqualTo(MentionNotificationState.NOTIFIED);
    }

    @Test
    void should_save_but_not_notify_when_the_mentioned_account_cannot_open_the_task() {
        TaskDto taskDto = buildTask(mentionOf(BOB));
        when(taskAccessValidator.hasTaskAccess(BOB, taskDto)).thenReturn(false);

        taskMentionService.saveAndNotifyMentionsOfNewTask(ADA, SESSION_ID, taskDto);

        InitializeMentionVo saved = captureSavedMention();
        assertThat(saved.getNotificationState()).isEqualTo(MentionNotificationState.NO_ACCESS);
        verifyNoInteractions(mentionReachOutService);
    }

    @Test
    void should_skip_a_self_mention() {
        TaskDto taskDto = buildTask(mentionOf(ADA));

        taskMentionService.saveAndNotifyMentionsOfNewTask(ADA, SESSION_ID, taskDto);

        verifyNoInteractions(taskAccessValidator, mentionReachOutService, mentionOperationService);
    }

    @Test
    void should_do_nothing_when_a_description_edit_adds_no_mention() {
        TaskDto before = buildTask("<p>Hi " + mentionOf(BOB) + "</p>");
        TaskDto after = buildTask("<p>Hi, " + mentionOf(BOB) + "</p>");

        taskMentionService.saveAndNotifyMentionsAddedToDescription(ADA, SESSION_ID, before, after);

        verifyNoInteractions(taskAccessValidator, mentionReachOutService, mentionOperationService);
    }

    @Test
    void should_notify_only_the_account_added_to_a_description() {
        TaskDto before = buildTask(mentionOf(BOB));
        TaskDto after = buildTask(mentionOf(BOB) + mentionOf(CEM));
        when(taskAccessValidator.hasTaskAccess(CEM, after)).thenReturn(true);

        taskMentionService.saveAndNotifyMentionsAddedToDescription(ADA, SESSION_ID, before, after);

        InitializeMentionVo saved = captureSavedMention();
        assertThat(saved.getMentionedAccountId()).isEqualTo(CEM);
    }

    @Test
    void should_do_nothing_when_a_new_task_has_no_description() {
        TaskDto taskDto = buildTask(null);
        taskDto.setDescription(null);

        taskMentionService.saveAndNotifyMentionsOfNewTask(ADA, SESSION_ID, taskDto);

        verifyNoInteractions(taskAccessValidator, mentionReachOutService, mentionOperationService);
    }

    @Test
    void should_read_the_saved_text_of_a_new_comment() {
        TaskDto taskDto = buildTask(null);
        CommentDto commentDto = new CommentDto();
        commentDto.setCommentId("comment-1");
        commentDto.setRichTextId("rich-text-1");
        when(richTextRetrieveService.retrieveOptional("rich-text-1")).thenReturn(Optional.of(buildRichText(mentionOf(BOB))));
        when(taskAccessValidator.hasTaskAccess(BOB, taskDto)).thenReturn(true);

        taskMentionService.saveAndNotifyMentionsOfNewComment(ADA, SESSION_ID, commentDto, taskDto);

        InitializeMentionVo saved = captureSavedMention();
        assertThat(saved.getSourceType()).isEqualTo(MentionSourceType.TASK_COMMENT);
        assertThat(saved.getSourceId()).isEqualTo("comment-1");
    }

    @Test
    void should_still_handle_the_other_mention_when_one_fails() {
        TaskDto taskDto = buildTask(mentionOf(BOB) + mentionOf(CEM));
        when(taskAccessValidator.hasTaskAccess(CEM, taskDto)).thenReturn(true);
        doThrow(new IllegalStateException("database is down")).when(taskAccessValidator).hasTaskAccess(BOB, taskDto);

        taskMentionService.saveAndNotifyMentionsOfNewTask(ADA, SESSION_ID, taskDto);

        InitializeMentionVo saved = captureSavedMention();
        assertThat(saved.getMentionedAccountId()).isEqualTo(CEM);
    }

    private InitializeMentionVo captureSavedMention() {
        ArgumentCaptor<InitializeMentionVo> initializeMentionVoCaptor = ArgumentCaptor.forClass(InitializeMentionVo.class);
        verify(mentionOperationService).initializeMention(initializeMentionVoCaptor.capture());
        return initializeMentionVoCaptor.getValue();
    }

    private String mentionOf(String accountId) {
        return "<span data-type=\"mention\" data-account-id=\"" + accountId + "\">&#64;name</span>";
    }

    private TaskDto buildTask(String description) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setDescription(buildRichText(description));
        return taskDto;
    }

    private RichTextDto buildRichText(String value) {
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setValue(value);
        return richTextDto;
    }
}
