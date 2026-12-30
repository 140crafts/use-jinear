package co.jinear.core.service.task.taskreachout;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.PendingTaskNotificationConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.dto.task.PendingTaskNotificationDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.lock.LockService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.subscription.TaskSubscriptionListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PendingTaskNotificationSendServiceTest extends BaseTest {

    private static final String LOCK_KEY = "pending-task-notifications";
    private static final String BOB = "account-bob";
    private static final String CEM = "account-cem";
    private static final String TASK_ID = "task-1";
    private static final String OTHER_TASK_ID = "task-2";

    @Mock
    private LockService lockService;
    @Mock
    private PendingTaskNotificationRetrieveService pendingTaskNotificationRetrieveService;
    @Mock
    private PendingTaskNotificationOperationService pendingTaskNotificationOperationService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskSubscriptionListingService taskSubscriptionListingService;
    @Mock
    private TaskReachOutService taskReachOutService;
    @Captor
    private ArgumentCaptor<List<NotifyTaskSubscribersVo>> changesOfTaskCaptor;
    @Captor
    private ArgumentCaptor<Date> lastChangedBeforeCaptor;
    @Captor
    private ArgumentCaptor<Date> firstChangedBeforeCaptor;

    private PendingTaskNotificationSendService pendingTaskNotificationSendService;

    @BeforeEach
    void setUp() {
        pendingTaskNotificationSendService = new PendingTaskNotificationSendService(
                lockService,
                pendingTaskNotificationRetrieveService,
                pendingTaskNotificationOperationService,
                taskRetrieveService,
                taskSubscriptionListingService,
                Mappers.getMapper(PendingTaskNotificationConverter.class),
                taskReachOutService
        );
    }

    @Test
    void should_delete_the_pending_rows_before_it_sends_one_message_to_each_subscriber() {
        TaskDto taskDto = givenTask(TASK_ID);
        TaskSubscriptionWithCommunicationPreferencesDto bob = buildSubscriber(BOB);
        TaskSubscriptionWithCommunicationPreferencesDto cem = buildSubscriber(CEM);
        givenPendingNotifications(
                buildPendingNotification("pending-1", TASK_ID, BOB, WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS),
                buildPendingNotification("pending-2", TASK_ID, CEM, WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS),
                buildPendingNotification("pending-3", TASK_ID, BOB, WorkspaceActivityType.TASK_CHANGE_DUE_DATE));
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of(bob, cem));

        pendingTaskNotificationSendService.sendPendingNotificationsOfTasksNotBeingChanged();

        InOrder inOrder = Mockito.inOrder(lockService, pendingTaskNotificationOperationService, taskReachOutService);
        inOrder.verify(lockService).lock(LOCK_KEY, LockSourceType.PENDING_TASK_NOTIFICATION_SEND);
        inOrder.verify(pendingTaskNotificationOperationService).deleteAll(List.of("pending-1", "pending-2", "pending-3"));
        inOrder.verify(taskReachOutService).notifySubscriberOfCombinedChanges(eq(bob), changesOfTaskCaptor.capture());
        inOrder.verify(taskReachOutService).notifySubscriberOfCombinedChanges(eq(cem), any());
        inOrder.verify(lockService).unlock(LOCK_KEY, LockSourceType.PENDING_TASK_NOTIFICATION_SEND);
        assertThat(changesOfTaskCaptor.getValue())
                .allSatisfy(change -> assertThat(change.getTaskDto()).isSameAs(taskDto))
                .extracting(NotifyTaskSubscribersVo::getWorkspaceActivityType)
                .containsExactly(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS, WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
    }

    @Test
    void should_send_nothing_to_an_account_that_does_not_follow_the_task_any_more() {
        givenTask(TASK_ID);
        TaskSubscriptionWithCommunicationPreferencesDto cem = buildSubscriber(CEM);
        givenPendingNotifications(buildPendingNotification("pending-1", TASK_ID, BOB, WorkspaceActivityType.EDIT_TASK_TITLE));
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of(cem));

        pendingTaskNotificationSendService.sendPendingNotificationsOfTasksNotBeingChanged();

        verify(pendingTaskNotificationOperationService).deleteAll(List.of("pending-1"));
        verifyNoInteractions(taskReachOutService);
    }

    @Test
    void should_still_send_the_notifications_of_other_tasks_when_one_task_does_not_exist() {
        givenTask(OTHER_TASK_ID);
        TaskSubscriptionWithCommunicationPreferencesDto bob = buildSubscriber(BOB);
        givenPendingNotifications(
                buildPendingNotification("pending-1", TASK_ID, BOB, WorkspaceActivityType.EDIT_TASK_TITLE),
                buildPendingNotification("pending-2", OTHER_TASK_ID, BOB, WorkspaceActivityType.EDIT_TASK_TITLE));
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenThrow(new NotFoundException());
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(OTHER_TASK_ID)).thenReturn(List.of(bob));

        pendingTaskNotificationSendService.sendPendingNotificationsOfTasksNotBeingChanged();

        verify(taskReachOutService).notifySubscriberOfCombinedChanges(eq(bob), any());
        verify(lockService).unlock(LOCK_KEY, LockSourceType.PENDING_TASK_NOTIFICATION_SEND);
    }

    @Test
    void should_wait_for_thirty_seconds_without_a_change_and_five_minutes_at_most() {
        pendingTaskNotificationSendService.sendPendingNotificationsOfTasksNotBeingChanged();

        verify(pendingTaskNotificationRetrieveService).retrieveAllOfTasksLastChangedBeforeOrFirstChangedBefore(lastChangedBeforeCaptor.capture(), firstChangedBeforeCaptor.capture());
        long millisBetweenBothLimits = lastChangedBeforeCaptor.getValue().getTime() - firstChangedBeforeCaptor.getValue().getTime();
        assertThat(lastChangedBeforeCaptor.getValue()).isCloseTo(new Date(System.currentTimeMillis() - 30_000), 5_000);
        assertThat(millisBetweenBothLimits).isEqualTo(270_000);
    }

    @Test
    void should_skip_when_another_run_is_in_progress() {
        doThrow(new LockedException(LockSourceType.PENDING_TASK_NOTIFICATION_SEND, LOCK_KEY)).when(lockService).lock(LOCK_KEY, LockSourceType.PENDING_TASK_NOTIFICATION_SEND);

        pendingTaskNotificationSendService.sendPendingNotificationsOfTasksNotBeingChanged();

        verify(lockService, never()).unlock(any(), any());
        verifyNoMoreInteractions(pendingTaskNotificationRetrieveService, pendingTaskNotificationOperationService, taskReachOutService);
    }

    private void givenPendingNotifications(PendingTaskNotificationDto... pendingNotifications) {
        when(pendingTaskNotificationRetrieveService.retrieveAllOfTasksLastChangedBeforeOrFirstChangedBefore(any(), any())).thenReturn(List.of(pendingNotifications));
    }

    private TaskDto givenTask(String taskId) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(taskId);
        when(taskRetrieveService.retrievePlain(taskId)).thenReturn(taskDto);
        return taskDto;
    }

    private PendingTaskNotificationDto buildPendingNotification(String pendingTaskNotificationId, String taskId, String accountId, WorkspaceActivityType workspaceActivityType) {
        PendingTaskNotificationDto pendingTaskNotificationDto = new PendingTaskNotificationDto();
        pendingTaskNotificationDto.setPendingTaskNotificationId(pendingTaskNotificationId);
        pendingTaskNotificationDto.setTaskId(taskId);
        pendingTaskNotificationDto.setAccountId(accountId);
        pendingTaskNotificationDto.setWorkspaceActivityType(workspaceActivityType);
        return pendingTaskNotificationDto;
    }

    private TaskSubscriptionWithCommunicationPreferencesDto buildSubscriber(String accountId) {
        return new TaskSubscriptionWithCommunicationPreferencesDto(TASK_ID, accountId, accountId + "@jinear.test", LocaleType.EN, "Europe/Istanbul", true, true);
    }
}
