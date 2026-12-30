package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CombinedTaskChangesNotificationConverterTest extends BaseTest {

    private static final String SESSION_ID = "session-1";
    private static final String OTHER_SESSION_ID = "session-2";
    private static final String TASK_TEXT = "[jit-1] Fix login";

    private final TaskSubscriptionWithCommunicationPreferencesDto subscriber = new TaskSubscriptionWithCommunicationPreferencesDto();

    @Mock
    private TaskSubscriptionNotificationSendConverter taskSubscriptionNotificationSendConverter;
    @Mock
    private TaskSubscriptionMailSendConverter taskSubscriptionMailSendConverter;

    private CombinedTaskChangesNotificationConverter combinedTaskChangesNotificationConverter;

    @BeforeEach
    void setUp() {
        combinedTaskChangesNotificationConverter = new CombinedTaskChangesNotificationConverter(
                taskSubscriptionNotificationSendConverter,
                taskSubscriptionMailSendConverter
        );
    }

    @Test
    void should_name_each_kind_of_change_one_time_in_the_notification() {
        List<NotifyTaskSubscribersVo> changes = List.of(
                givenNotification("Status Changed", NotificationType.TASK_UPDATE_WORKFLOW_STATUS, SESSION_ID),
                givenNotification("Due Date Changed", NotificationType.TASK_CHANGE_DUE_DATE, SESSION_ID),
                givenNotification("Status Changed", NotificationType.TASK_UPDATE_WORKFLOW_STATUS, SESSION_ID));

        NotificationSendVo combined = combinedTaskChangesNotificationConverter.mapToNotificationSendVo(subscriber, changes);

        assertThat(combined.getTitle()).isEqualTo("Status Changed, Due Date Changed");
        assertThat(combined.getText()).isEqualTo(TASK_TEXT);
        assertThat(combined.getNotificationType()).isEqualTo(NotificationType.WORKSPACE_ACTIVITY);
        assertThat(combined.getSenderSessionId()).isEqualTo(SESSION_ID);
    }

    @Test
    void should_keep_the_title_and_type_of_a_change_that_repeats() {
        List<NotifyTaskSubscribersVo> changes = List.of(
                givenNotification("Checklist Item Status Changed", NotificationType.CHECKLIST_ITEM_CHECKED_STATUS_CHANGED, SESSION_ID),
                givenNotification("Checklist Item Status Changed", NotificationType.CHECKLIST_ITEM_CHECKED_STATUS_CHANGED, SESSION_ID));

        NotificationSendVo combined = combinedTaskChangesNotificationConverter.mapToNotificationSendVo(subscriber, changes);

        assertThat(combined.getTitle()).isEqualTo("Checklist Item Status Changed");
        assertThat(combined.getNotificationType()).isEqualTo(NotificationType.CHECKLIST_ITEM_CHECKED_STATUS_CHANGED);
    }

    @Test
    void should_have_no_sender_session_when_different_sessions_changed_the_task() {
        List<NotifyTaskSubscribersVo> changes = List.of(
                givenNotification("Status Changed", NotificationType.TASK_UPDATE_WORKFLOW_STATUS, SESSION_ID),
                givenNotification("Due Date Changed", NotificationType.TASK_CHANGE_DUE_DATE, OTHER_SESSION_ID));

        NotificationSendVo combined = combinedTaskChangesNotificationConverter.mapToNotificationSendVo(subscriber, changes);

        assertThat(combined.getSenderSessionId()).isNull();
    }

    @Test
    void should_stay_a_new_task_notification_when_the_new_task_is_changed_quickly() {
        List<NotifyTaskSubscribersVo> changes = List.of(
                givenNotification("New Task", NotificationType.TASK_INITIALIZED, SESSION_ID),
                givenNotification("Due Date Changed", NotificationType.TASK_CHANGE_DUE_DATE, SESSION_ID));

        NotificationSendVo combined = combinedTaskChangesNotificationConverter.mapToNotificationSendVo(subscriber, changes);

        assertThat(combined.getNotificationType()).isEqualTo(NotificationType.TASK_INITIALIZED);
    }

    @Test
    void should_shorten_a_title_that_does_not_fit_in_the_notification_event() {
        List<NotifyTaskSubscribersVo> changes = IntStream.range(0, 20)
                .mapToObj(index -> givenNotification("Custom Field Number " + index + " Changed", NotificationType.TASK_UPDATE_CUSTOM_FIELD, SESSION_ID))
                .toList();

        NotificationSendVo combined = combinedTaskChangesNotificationConverter.mapToNotificationSendVo(subscriber, changes);

        assertThat(combined.getTitle()).hasSize(255).endsWith("...");
    }

    @Test
    void should_name_each_kind_of_change_in_the_subject_and_the_body_of_one_mail() {
        List<NotifyTaskSubscribersVo> changes = List.of(givenMail("Status Changed"), givenMail("Due Date Changed"), givenMail("Status Changed"));

        GenericInfoWithSubInfoMailWithCtaButtonVo combined = combinedTaskChangesNotificationConverter.mapToMailVo(subscriber, changes);

        assertThat(combined.getMailTitle()).isEqualTo("[jit-1] Fix login Status Changed, Due Date Changed");
        assertThat(combined.getMailBodyTitle()).isEqualTo("Status Changed, Due Date Changed");
        assertThat(combined.getMailBodyText()).isEqualTo(TASK_TEXT);
    }

    private NotifyTaskSubscribersVo givenNotification(String title, NotificationType notificationType, String senderSessionId) {
        NotifyTaskSubscribersVo change = new NotifyTaskSubscribersVo();
        NotificationSendVo notificationSendVo = new NotificationSendVo();
        notificationSendVo.setTitle(title);
        notificationSendVo.setText(TASK_TEXT);
        notificationSendVo.setNotificationType(notificationType);
        notificationSendVo.setSenderSessionId(senderSessionId);
        when(taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscriber, change)).thenReturn(notificationSendVo);
        return change;
    }

    private NotifyTaskSubscribersVo givenMail(String bodyTitle) {
        NotifyTaskSubscribersVo change = new NotifyTaskSubscribersVo();
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        mailVo.setMailTitle(TASK_TEXT + " " + bodyTitle);
        mailVo.setMailBodyTitle(bodyTitle);
        mailVo.setMailBodyText(TASK_TEXT);
        when(taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscriber, change)).thenReturn(mailVo);
        return change;
    }
}
