package co.jinear.core.service.task.taskreachout;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.ChangedTasksNotificationConverter;
import co.jinear.core.converter.task.TaskSubscriptionMailSendConverter;
import co.jinear.core.converter.task.TaskSubscriptionNotificationSendConverter;
import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.ChangedTasksOfSubscriberVo;
import co.jinear.core.model.vo.task.NotifySubscribersOfChangedTasksVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.notification.NotificationCreateService;
import co.jinear.core.service.task.subscription.TaskSubscriptionListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReachOutServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String SECOND_TASK_ID = "task-2";
    private static final String THIRD_TASK_ID = "task-3";
    private static final String SESSION_ID = "session-1";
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
    @Mock
    private ChangedTasksNotificationConverter changedTasksNotificationConverter;
    @Captor
    private ArgumentCaptor<ChangedTasksOfSubscriberVo> changedTasksOfSubscriberVoCaptor;
    @Captor
    private ArgumentCaptor<NotifyTaskSubscribersVo> notifyTaskSubscribersVoCaptor;

    private TaskReachOutService taskReachOutService;

    @BeforeEach
    void setUp() {
        taskReachOutService = new TaskReachOutService(
                taskSubscriptionListingService,
                notificationCreateService,
                mailService,
                taskSubscriptionNotificationSendConverter,
                taskSubscriptionMailSendConverter,
                changedTasksNotificationConverter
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

    @Test
    void should_send_one_summary_of_the_subscribed_tasks_to_each_subscriber_of_many_changed_tasks() throws Exception {
        ChangedTaskDto firstTask = buildChangedTask(TASK_ID, WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);
        ChangedTaskDto secondTask = buildChangedTask(SECOND_TASK_ID, WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);
        ChangedTaskDto thirdTask = buildChangedTask(THIRD_TASK_ID, WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);
        List<TaskSubscriptionWithCommunicationPreferencesDto> subscriptions = List.of(
                buildSubscription(TASK_ID, PUSH_ONLY_ACCOUNT_ID, false, true),
                buildSubscription(TASK_ID, MAIL_ONLY_ACCOUNT_ID, true, false),
                buildSubscription(TASK_ID, SILENT_ACCOUNT_ID, false, false),
                buildSubscription(SECOND_TASK_ID, PUSH_ONLY_ACCOUNT_ID, false, true),
                buildSubscription(SECOND_TASK_ID, SILENT_ACCOUNT_ID, false, false),
                buildSubscription(THIRD_TASK_ID, MAIL_ONLY_ACCOUNT_ID, true, false));
        NotificationSendVo notificationSendVo = new NotificationSendVo();
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        when(taskSubscriptionListingService.retrieveSubscribersOfEachTaskWithCommunicationInfo(List.of(TASK_ID, SECOND_TASK_ID, THIRD_TASK_ID))).thenReturn(subscriptions);
        when(changedTasksNotificationConverter.mapToNotificationSendVo(any())).thenReturn(notificationSendVo);
        when(changedTasksNotificationConverter.mapToMailVo(any())).thenReturn(mailVo);

        taskReachOutService.notifySubscribersOfChangedTasks(buildNotifySubscribersOfChangedTasksVo(firstTask, secondTask, thirdTask));

        verify(changedTasksNotificationConverter).mapToNotificationSendVo(changedTasksOfSubscriberVoCaptor.capture());
        verify(changedTasksNotificationConverter).mapToMailVo(changedTasksOfSubscriberVoCaptor.capture());
        ChangedTasksOfSubscriberVo pushed = changedTasksOfSubscriberVoCaptor.getAllValues().getFirst();
        ChangedTasksOfSubscriberVo mailed = changedTasksOfSubscriberVoCaptor.getAllValues().getLast();
        assertThat(pushed.getSubscriber().getAccountId()).isEqualTo(PUSH_ONLY_ACCOUNT_ID);
        assertThat(pushed.getChangedTasks()).containsExactly(firstTask, secondTask);
        assertThat(pushed.getPerformingAccountSessionId()).isEqualTo(SESSION_ID);
        assertThat(mailed.getSubscriber().getAccountId()).isEqualTo(MAIL_ONLY_ACCOUNT_ID);
        assertThat(mailed.getChangedTasks()).containsExactly(firstTask, thirdTask);
        verify(notificationCreateService).create(notificationSendVo);
        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
        verifyNoInteractions(taskSubscriptionNotificationSendConverter, taskSubscriptionMailSendConverter);
    }

    @Test
    void should_send_the_message_of_one_task_when_subscriber_follows_only_one_of_the_changed_tasks() {
        ChangedTaskDto firstTask = buildChangedTask(TASK_ID, WorkspaceActivityType.TASK_CHANGE_ASSIGNED_DATE, WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
        ChangedTaskDto secondTask = buildChangedTask(SECOND_TASK_ID, WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(TASK_ID, PUSH_ONLY_ACCOUNT_ID, false, true);
        when(taskSubscriptionListingService.retrieveSubscribersOfEachTaskWithCommunicationInfo(List.of(TASK_ID, SECOND_TASK_ID))).thenReturn(List.of(subscription));
        when(taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(eq(subscription), any())).thenReturn(new NotificationSendVo());

        taskReachOutService.notifySubscribersOfChangedTasks(buildNotifySubscribersOfChangedTasksVo(firstTask, secondTask));

        verify(taskSubscriptionNotificationSendConverter, times(2)).mapToNotificationSendVo(eq(subscription), notifyTaskSubscribersVoCaptor.capture());
        assertThat(notifyTaskSubscribersVoCaptor.getAllValues())
                .extracting(NotifyTaskSubscribersVo::getWorkspaceActivityType)
                .containsExactly(WorkspaceActivityType.TASK_CHANGE_ASSIGNED_DATE, WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
        assertThat(notifyTaskSubscribersVoCaptor.getAllValues())
                .allSatisfy(notifyTaskSubscribersVo -> assertThat(notifyTaskSubscribersVo.getTaskDto()).isSameAs(firstTask.getTaskDto()))
                .allSatisfy(notifyTaskSubscribersVo -> assertThat(notifyTaskSubscribersVo.getPerformingAccountSessionId()).isEqualTo(SESSION_ID));
        verify(notificationCreateService, times(2)).create(any());
        verifyNoInteractions(changedTasksNotificationConverter, mailService);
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
        return buildSubscription(TASK_ID, accountId, hasEmailPermission, hasPushNotificationPermission);
    }

    private NotifySubscribersOfChangedTasksVo buildNotifySubscribersOfChangedTasksVo(ChangedTaskDto... changedTasks) {
        NotifySubscribersOfChangedTasksVo notifySubscribersOfChangedTasksVo = new NotifySubscribersOfChangedTasksVo();
        notifySubscribersOfChangedTasksVo.setChangedTasks(List.of(changedTasks));
        notifySubscribersOfChangedTasksVo.setPerformingAccountSessionId(SESSION_ID);
        return notifySubscribersOfChangedTasksVo;
    }

    private ChangedTaskDto buildChangedTask(String taskId, WorkspaceActivityType... activityTypes) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(taskId);
        return new ChangedTaskDto(taskDto, List.of(activityTypes));
    }

    private TaskSubscriptionWithCommunicationPreferencesDto buildSubscription(String taskId, String accountId, Boolean hasEmailPermission, Boolean hasPushNotificationPermission) {
        return new TaskSubscriptionWithCommunicationPreferencesDto(taskId, accountId, accountId + "@jinear.test", LocaleType.EN, "Europe/Istanbul", hasEmailPermission, hasPushNotificationPermission);
    }
}
