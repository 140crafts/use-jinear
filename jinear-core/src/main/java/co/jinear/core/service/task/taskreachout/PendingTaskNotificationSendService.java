package co.jinear.core.service.task.taskreachout;

import co.jinear.core.converter.task.PendingTaskNotificationConverter;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.dto.task.PendingTaskNotificationDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.lock.LockService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.subscription.TaskSubscriptionListingService;
import co.jinear.core.system.util.DateHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PendingTaskNotificationSendService {

    private static final int SECONDS_WITHOUT_A_CHANGE = 30;
    private static final int MAXIMUM_WAIT_MINUTES = 5;
    private static final String SEND_LOCK_KEY = "pending-task-notifications";

    private final LockService lockService;
    private final PendingTaskNotificationRetrieveService pendingTaskNotificationRetrieveService;
    private final PendingTaskNotificationOperationService pendingTaskNotificationOperationService;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskSubscriptionListingService taskSubscriptionListingService;
    private final PendingTaskNotificationConverter pendingTaskNotificationConverter;
    private final TaskReachOutService taskReachOutService;

    public void sendPendingNotificationsOfTasksNotBeingChanged() {
        if (!tryAcquireSendLock()) {
            log.info("Send pending task notifications skipped, another run is in progress.");
            return;
        }
        try {
            Date now = DateHelper.now();
            Date lastChangedBefore = DateHelper.substractSeconds(now, SECONDS_WITHOUT_A_CHANGE);
            Date firstChangedBefore = DateHelper.substractMinutes(now, MAXIMUM_WAIT_MINUTES);
            Map<String, List<PendingTaskNotificationDto>> pendingNotificationsByTaskId = pendingTaskNotificationRetrieveService
                    .retrieveAllOfTasksLastChangedBeforeOrFirstChangedBefore(lastChangedBefore, firstChangedBefore)
                    .stream()
                    .collect(Collectors.groupingBy(PendingTaskNotificationDto::getTaskId));
            pendingNotificationsByTaskId.forEach(this::trySendNotificationsOfTask);
        } finally {
            lockService.unlock(SEND_LOCK_KEY, LockSourceType.PENDING_TASK_NOTIFICATION_SEND);
        }
    }

    private void trySendNotificationsOfTask(String taskId, List<PendingTaskNotificationDto> pendingNotificationsOfTask) {
        try {
            deletePendingNotifications(pendingNotificationsOfTask);
            TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
            Map<String, List<PendingTaskNotificationDto>> pendingNotificationsByAccountId = pendingNotificationsOfTask.stream()
                    .collect(Collectors.groupingBy(PendingTaskNotificationDto::getAccountId));
            taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(taskId)
                    .stream()
                    .filter(subscriber -> pendingNotificationsByAccountId.containsKey(subscriber.getAccountId()))
                    .forEach(subscriber -> sendCombinedNotification(subscriber, taskDto, pendingNotificationsByAccountId.get(subscriber.getAccountId())));
        } catch (Exception e) {
            log.error("Send pending notifications of task has failed. taskId: {}", taskId, e);
        }
    }

    private void deletePendingNotifications(List<PendingTaskNotificationDto> pendingNotifications) {
        List<String> pendingTaskNotificationIds = pendingNotifications.stream()
                .map(PendingTaskNotificationDto::getPendingTaskNotificationId)
                .toList();
        pendingTaskNotificationOperationService.deleteAll(pendingTaskNotificationIds);
    }

    private void sendCombinedNotification(TaskSubscriptionWithCommunicationPreferencesDto subscriber, TaskDto taskDto, List<PendingTaskNotificationDto> pendingNotificationsOfSubscriber) {
        List<NotifyTaskSubscribersVo> changesOfTask = pendingNotificationsOfSubscriber.stream()
                .map(pendingNotification -> pendingTaskNotificationConverter.mapToNotifyVo(pendingNotification, taskDto))
                .toList();
        taskReachOutService.notifySubscriberOfCombinedChanges(subscriber, changesOfTask);
    }

    private boolean tryAcquireSendLock() {
        try {
            lockService.lock(SEND_LOCK_KEY, LockSourceType.PENDING_TASK_NOTIFICATION_SEND);
            return true;
        } catch (LockedException e) {
            return false;
        }
    }
}
