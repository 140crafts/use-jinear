package co.jinear.core.converter.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.MentionNotificationVo;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.mail.LocaleStringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class MentionNotificationConverterTest extends BaseTest {

    private static final String TASK_TAG = "jit-12";
    private static final String TASK_URL = "https://app.jinear.test/jinear-it/task/jit-12";

    @Mock
    private LocaleStringService localeStringService;

    private MentionNotificationConverter mentionNotificationConverter;
    private MentionReachOutVo mentionReachOutVo;

    @BeforeEach
    void setUp() {
        mentionNotificationConverter = new MentionNotificationConverter(localeStringService);
        mentionReachOutVo = new MentionReachOutVo();
        mentionReachOutVo.setWorkspaceId("workspace-1");
        mentionReachOutVo.setProjectId("project-1");
        mentionReachOutVo.setTaskId("task-1");
        mentionReachOutVo.setTaskTag(TASK_TAG);
        mentionReachOutVo.setText("[jit-12] Write release notes");
        mentionReachOutVo.setUrl(TASK_URL);
        mentionReachOutVo.setMentionedBySessionId("session-1");
    }

    @Test
    void should_map_notification_of_a_description_mention() {
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_DESCRIPTION, LocaleType.TR)).thenReturn("${mentionedByUsername} mentioned you");

        NotificationSendVo notificationSendVo = mentionNotificationConverter.mapToNotificationSendVo(buildVo(MentionSourceType.TASK_DESCRIPTION, "ada", true));

        assertThat(notificationSendVo.getAccountId()).isEqualTo("account-bob");
        assertThat(notificationSendVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(notificationSendVo.getProjectId()).isEqualTo("project-1");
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
        mentionReachOutVo.setText("[jit-12] 100% ${mentionedByUsername}");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_COMMENT, LocaleType.TR)).thenReturn("${mentionedByUsername} mentioned you in a comment");

        NotificationSendVo notificationSendVo = mentionNotificationConverter.mapToNotificationSendVo(buildVo(MentionSourceType.TASK_COMMENT, "${mentionedByUsername}", false));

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

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = mentionNotificationConverter.mapToMailVo(buildVo(MentionSourceType.TASK_COMMENT, "ada", true));

        assertThat(mailVo.getEmail()).isEqualTo("bob@jinear.test");
        assertThat(mailVo.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(mailVo.getMailTitle()).isEqualTo("[jit-12] Write release notes ada mentioned you in a comment");
        assertThat(mailVo.getMailBodyTitle()).isEqualTo("ada mentioned you in a comment");
        assertThat(mailVo.getMailBodyText()).isEqualTo("[jit-12] Write release notes");
        assertThat(mailVo.getMailBodySubtext()).isEqualTo("Visit the task");
        assertThat(mailVo.getCtaLabel()).isEqualTo("Go to task");
        assertThat(mailVo.getHref()).isEqualTo(TASK_URL);
    }

    @Test
    void should_map_notification_and_mail_of_a_mention_in_a_note_without_a_title() {
        mentionReachOutVo.setProjectId(null);
        mentionReachOutVo.setTaskId(null);
        mentionReachOutVo.setTaskTag(null);
        mentionReachOutVo.setText(" ");
        when(localeStringService.retrieveLocalString(LocaleStringType.NOTE_MENTION_NOTIFICATION_TITLE, LocaleType.TR)).thenReturn("${mentionedByUsername} mentioned you in a note");
        when(localeStringService.retrieveLocalString(LocaleStringType.NOTE_MENTION_NOTIFICATION_UNTITLED_NOTE, LocaleType.TR)).thenReturn("Untitled");
        when(localeStringService.retrieveLocalString(LocaleStringType.NOTE_MENTION_NOTIFICATION_SUBTEXT, LocaleType.TR)).thenReturn("Visit the note");
        when(localeStringService.retrieveLocalString(LocaleStringType.NOTE_MENTION_NOTIFICATION_CTA_LABEL, LocaleType.TR)).thenReturn("Go to note");
        MentionNotificationVo mentionNotificationVo = buildVo(MentionSourceType.NOTE, "ada", true);

        NotificationSendVo notificationSendVo = mentionNotificationConverter.mapToNotificationSendVo(mentionNotificationVo);
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = mentionNotificationConverter.mapToMailVo(mentionNotificationVo);

        assertThat(notificationSendVo.getTitle()).isEqualTo("ada mentioned you in a note");
        assertThat(notificationSendVo.getText()).isEqualTo("Untitled");
        assertThat(notificationSendVo.getTaskId()).isNull();
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.NOTE_MENTION);
        assertThat(mailVo.getMailBodyText()).isEqualTo("Untitled");
        assertThat(mailVo.getMailBodySubtext()).isEqualTo("Visit the note");
        assertThat(mailVo.getCtaLabel()).isEqualTo("Go to note");
    }

    private MentionNotificationVo buildVo(MentionSourceType sourceType, String mentionedByUsername, boolean hasPushNotificationPermission) {
        mentionReachOutVo.setSourceType(sourceType);
        MentionNotificationVo mentionNotificationVo = new MentionNotificationVo();
        mentionNotificationVo.setMentionReachOutVo(mentionReachOutVo);
        mentionNotificationVo.setMentionedAccountId("account-bob");
        mentionNotificationVo.setMentionedAccountEmail("bob@jinear.test");
        mentionNotificationVo.setMentionedAccountLocaleType(LocaleType.TR);
        mentionNotificationVo.setHasPushNotificationPermission(hasPushNotificationPermission);
        mentionNotificationVo.setMentionedByUsername(mentionedByUsername);
        return mentionNotificationVo;
    }
}
