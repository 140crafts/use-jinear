package co.jinear.core.converter.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.converter.task.TaskUrlConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.TaskMentionNotificationVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.mail.LocaleStringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskMentionNotificationConverterTest extends BaseTest {

    private static final String TASK_TAG = "jit-12";
    private static final String TASK_URL = "https://app.jinear.test/jinear-it/task/jit-12";

    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private TaskTagConverter taskTagConverter;
    @Mock
    private TaskUrlConverter taskUrlConverter;

    private TaskMentionNotificationConverter taskMentionNotificationConverter;
    private TaskDto taskDto;

    @BeforeEach
    void setUp() {
        taskMentionNotificationConverter = new TaskMentionNotificationConverter(localeStringService, taskTagConverter, taskUrlConverter);
        taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setTeamId("team-1");
        taskDto.setWorkspaceId("workspace-1");
        taskDto.setTitle("Write release notes");
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(taskUrlConverter.taskUrl(taskDto)).thenReturn(TASK_URL);
    }

    @Test
    void should_map_notification_of_a_description_mention() {
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_DESCRIPTION, LocaleType.TR)).thenReturn("${mentionedByUsername} mentioned you");

        NotificationSendVo notificationSendVo = taskMentionNotificationConverter.mapToNotificationSendVo(buildVo(MentionSourceType.TASK_DESCRIPTION, "ada", true));

        assertThat(notificationSendVo.getAccountId()).isEqualTo("account-bob");
        assertThat(notificationSendVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(notificationSendVo.getTeamId()).isEqualTo("team-1");
        assertThat(notificationSendVo.getTaskId()).isEqualTo("task-1");
        assertThat(notificationSendVo.getTaskTag()).isEqualTo(TASK_TAG);
        assertThat(notificationSendVo.getRelatedTaskTag()).isEqualTo(TASK_TAG);
        assertThat(notificationSendVo.getTitle()).isEqualTo("ada mentioned you");
        assertThat(notificationSendVo.getText()).isEqualTo("[jit-12] Write release notes");
        assertThat(notificationSendVo.getLaunchUrl()).isEqualTo(TASK_URL);
        assertThat(notificationSendVo.getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(notificationSendVo.getIsSilent()).isFalse();
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.TASK_DESCRIPTION_MENTION);
        assertThat(notificationSendVo.getSenderSessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_a_silent_notification_of_a_comment_mention_and_leave_user_text_as_it_is() {
        taskDto.setTitle("100% ${mentionedByUsername}");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_COMMENT, LocaleType.TR)).thenReturn("${mentionedByUsername} mentioned you in a comment");

        NotificationSendVo notificationSendVo = taskMentionNotificationConverter.mapToNotificationSendVo(buildVo(MentionSourceType.TASK_COMMENT, "${mentionedByUsername}", false));

        assertThat(notificationSendVo.getTitle()).isEqualTo("${mentionedByUsername} mentioned you in a comment");
        assertThat(notificationSendVo.getText()).isEqualTo("[jit-12] 100% ${mentionedByUsername}");
        assertThat(notificationSendVo.getIsSilent()).isTrue();
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.TASK_COMMENT_MENTION);
    }

    @Test
    void should_map_mail() {
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_COMMENT, LocaleType.TR)).thenReturn("${mentionedByUsername} mentioned you in a comment");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL, LocaleType.TR)).thenReturn("Visit the task");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL, LocaleType.TR)).thenReturn("Go to task");

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = taskMentionNotificationConverter.mapToMailVo(buildVo(MentionSourceType.TASK_COMMENT, "ada", true));

        assertThat(mailVo.getEmail()).isEqualTo("bob@jinear.test");
        assertThat(mailVo.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(mailVo.getMailTitle()).isEqualTo("[jit-12] Write release notes ada mentioned you in a comment");
        assertThat(mailVo.getMailBodyTitle()).isEqualTo("ada mentioned you in a comment");
        assertThat(mailVo.getMailBodyText()).isEqualTo("[jit-12] Write release notes");
        assertThat(mailVo.getMailBodySubtext()).isEqualTo("Visit the task");
        assertThat(mailVo.getCtaLabel()).isEqualTo("Go to task");
        assertThat(mailVo.getHref()).isEqualTo(TASK_URL);
    }

    private TaskMentionNotificationVo buildVo(MentionSourceType sourceType, String mentionedByUsername, boolean hasPushNotificationPermission) {
        TaskMentionNotificationVo taskMentionNotificationVo = new TaskMentionNotificationVo();
        taskMentionNotificationVo.setTaskDto(taskDto);
        taskMentionNotificationVo.setSourceType(sourceType);
        taskMentionNotificationVo.setMentionedAccountId("account-bob");
        taskMentionNotificationVo.setMentionedAccountEmail("bob@jinear.test");
        taskMentionNotificationVo.setMentionedAccountLocaleType(LocaleType.TR);
        taskMentionNotificationVo.setHasPushNotificationPermission(hasPushNotificationPermission);
        taskMentionNotificationVo.setMentionedByUsername(mentionedByUsername);
        taskMentionNotificationVo.setMentionedBySessionId("session-1");
        return taskMentionNotificationVo;
    }
}
