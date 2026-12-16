package co.jinear.core.service.task.taskreachout;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskSubscriptionMailSendConverter;
import co.jinear.core.converter.task.TaskSubscriptionNotificationSendConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.notification.NotificationCreateService;
import co.jinear.core.service.task.subscription.TaskSubscriptionListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReachOutServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String PUSH_ONLY_ACCOUNT_ID = "account-push";
    private static final String MAIL_ONLY_ACCOUNT_ID = "account-mail";
    private static final String SILENT_ACCOUNT_ID = "account-silent";

    @Mock
    private TaskSubscriptionListingService taskSubscriptionListingService;
    @Mock
    private NotificationCreateService notificationCreateService;
    @Mock
    private MailService mailService;
    @Mock
    private TaskSubscriptionNotificationSendConverter taskSubscriptionNotificationSendConverter;
    @Mock
    private TaskSubscriptionMailSendConverter taskSubscriptionMailSendConverter;

    private TaskReachOutService taskReachOutService;

    @BeforeEach
    void setUp() {
        taskReachOutService = new TaskReachOutService(
                taskSubscriptionListingService,
                notificationCreateService,
                mailService,
                taskSubscriptionNotificationSendConverter,
                taskSubscriptionMailSendConverter
        );
    }

    @Test
    void should_push_to_subscribers_with_push_permission_and_mail_subscribers_with_email_permission() throws Exception {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyTaskSubscribersVo();
        TaskSubscriptionWithCommunicationPreferencesDto pushOnlySubscriber = buildSubscriber(PUSH_ONLY_ACCOUNT_ID, false, true);
        TaskSubscriptionWithCommunicationPreferencesDto mailOnlySubscriber = buildSubscriber(MAIL_ONLY_ACCOUNT_ID, true, false);
        TaskSubscriptionWithCommunicationPreferencesDto silentSubscriber = buildSubscriber(SILENT_ACCOUNT_ID, false, false);
        List<TaskSubscriptionWithCommunicationPreferencesDto> subscribers = List.of(pushOnlySubscriber, mailOnlySubscriber, silentSubscriber);
        NotificationSendVo notificationSendVo = new NotificationSendVo();
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(subscribers);
        when(taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(pushOnlySubscriber, notifyTaskSubscribersVo)).thenReturn(notificationSendVo);
        when(taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(mailOnlySubscriber, notifyTaskSubscribersVo)).thenReturn(mailVo);

        taskReachOutService.notifyTaskSubscribers(notifyTaskSubscribersVo);

        verify(notificationCreateService).create(notificationSendVo);
        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
        verify(taskSubscriptionNotificationSendConverter, never()).mapToNotificationSendVo(mailOnlySubscriber, notifyTaskSubscribersVo);
        verify(taskSubscriptionNotificationSendConverter, never()).mapToNotificationSendVo(silentSubscriber, notifyTaskSubscribersVo);
        verify(taskSubscriptionMailSendConverter, never()).mapToGenericMailWithSubInfoMailVo(pushOnlySubscriber, notifyTaskSubscribersVo);
        verify(taskSubscriptionMailSendConverter, never()).mapToGenericMailWithSubInfoMailVo(silentSubscriber, notifyTaskSubscribersVo);
    }

    @Test
    void should_still_send_mail_when_push_notification_fails() throws Exception {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyTaskSubscribersVo();
        TaskSubscriptionWithCommunicationPreferencesDto subscriber = buildSubscriber(PUSH_ONLY_ACCOUNT_ID, true, true);
        List<TaskSubscriptionWithCommunicationPreferencesDto> subscribers = List.of(subscriber);
        NotificationSendVo notificationSendVo = new NotificationSendVo();
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(subscribers);
        when(taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscriber, notifyTaskSubscribersVo)).thenReturn(notificationSendVo);
        when(taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscriber, notifyTaskSubscribersVo)).thenReturn(mailVo);
        doThrow(new IllegalStateException("push provider is down")).when(notificationCreateService).create(notificationSendVo);

        taskReachOutService.notifyTaskSubscribers(notifyTaskSubscribersVo);

        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
    }

    @Test
    void should_swallow_mail_failure() throws Exception {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyTaskSubscribersVo();
        TaskSubscriptionWithCommunicationPreferencesDto subscriber = buildSubscriber(MAIL_ONLY_ACCOUNT_ID, true, false);
        List<TaskSubscriptionWithCommunicationPreferencesDto> subscribers = List.of(subscriber);
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(subscribers);
        when(taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscriber, notifyTaskSubscribersVo)).thenReturn(mailVo);
        doThrow(new IllegalStateException("smtp is down")).when(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);

        taskReachOutService.notifyTaskSubscribers(notifyTaskSubscribersVo);

        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
    }

    @Test
    void should_reach_nobody_when_task_has_no_subscriber() {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyTaskSubscribersVo();
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of());

        taskReachOutService.notifyTaskSubscribers(notifyTaskSubscribersVo);

        verifyNoInteractions(notificationCreateService, mailService, taskSubscriptionNotificationSendConverter, taskSubscriptionMailSendConverter);
    }

    private NotifyTaskSubscribersVo buildNotifyTaskSubscribersVo() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = new NotifyTaskSubscribersVo();
        notifyTaskSubscribersVo.setTaskDto(taskDto);
        notifyTaskSubscribersVo.setWorkspaceActivityType(WorkspaceActivityType.EDIT_TASK_TITLE);
        return notifyTaskSubscribersVo;
    }

    private TaskSubscriptionWithCommunicationPreferencesDto buildSubscriber(String accountId, Boolean hasEmailPermission, Boolean hasPushNotificationPermission) {
        return new TaskSubscriptionWithCommunicationPreferencesDto(accountId, accountId + "@jinear.test", LocaleType.EN, "Europe/Istanbul", hasEmailPermission, hasPushNotificationPermission);
    }
}
