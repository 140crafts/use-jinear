package co.jinear.core.service.task.taskreachout;

import co.jinear.core.converter.task.ChangedTasksNotificationConverter;
import co.jinear.core.converter.task.CombinedTaskChangesNotificationConverter;
import co.jinear.core.converter.task.PendingTaskNotificationConverter;
import co.jinear.core.converter.task.TaskSubscriptionMailSendConverter;
import co.jinear.core.converter.task.TaskSubscriptionNotificationSendConverter;
import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.ChangedTasksOfSubscriberVo;
import co.jinear.core.model.vo.task.InitializePendingTaskNotificationVo;
import co.jinear.core.model.vo.task.NotifySubscribersOfChangedTasksVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.notification.NotificationCreateService;
import co.jinear.core.service.task.subscription.TaskSubscriptionListingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskReachOutService {

    private final TaskSubscriptionListingService taskSubscriptionListingService;
    private final NotificationCreateService notificationCreateService;
    private final MailService mailService;
    private final TaskSubscriptionNotificationSendConverter taskSubscriptionNotificationSendConverter;
    private final TaskSubscriptionMailSendConverter taskSubscriptionMailSendConverter;
    private final ChangedTasksNotificationConverter changedTasksNotificationConverter;
    private final CombinedTaskChangesNotificationConverter combinedTaskChangesNotificationConverter;
    private final PendingTaskNotificationConverter pendingTaskNotificationConverter;
    private final PendingTaskNotificationOperationService pendingTaskNotificationOperationService;

    public void notifyTaskSubscribers(NotifyTaskSubscribersVo notifyTaskSubscribersVo) {
        log.info("Notify task subscribers has started. notifyTaskSubscribersVo: {}", notifyTaskSubscribersVo);
        List<TaskSubscriptionWithCommunicationPreferencesDto> taskSubscribers = taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(notifyTaskSubscribersVo.getTaskDto().getTaskId());
        notifyNowOrSaveAsPending(taskSubscribers, notifyTaskSubscribersVo);
    }

    public void notifySubscriberOfCombinedChanges(TaskSubscriptionWithCommunicationPreferencesDto subscriber, List<NotifyTaskSubscribersVo> changesOfTask) {
        log.info("Notify subscriber of combined changes has started. accountId: {}, taskId: {}, changeCount: {}", subscriber.getAccountId(), subscriber.getTaskId(), changesOfTask.size());
        if (Boolean.TRUE.equals(subscriber.getHasPushNotificationPermission())) {
            NotificationSendVo notificationSendVo = combinedTaskChangesNotificationConverter.mapToNotificationSendVo(subscriber, changesOfTask);
            createPushNotification(notificationSendVo);
        }
        if (Boolean.TRUE.equals(subscriber.getHasEmailPermission())) {
            GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = combinedTaskChangesNotificationConverter.mapToMailVo(subscriber, changesOfTask);
            createMail(mailVo);
        }
    }

    public void notifySubscribersOfChangedTasks(NotifySubscribersOfChangedTasksVo notifySubscribersOfChangedTasksVo) {
        List<ChangedTaskDto> changedTasks = notifySubscribersOfChangedTasksVo.getChangedTasks();
        log.info("Notify subscribers of changed tasks has started. changedTaskCount: {}", changedTasks.size());
        List<String> changedTaskIds = changedTasks.stream()
                .map(ChangedTaskDto::getTaskDto)
                .map(TaskDto::getTaskId)
                .toList();
        taskSubscriptionListingService.retrieveSubscribersOfEachTaskWithCommunicationInfo(changedTaskIds)
                .stream()
                .collect(Collectors.groupingBy(TaskSubscriptionWithCommunicationPreferencesDto::getAccountId))
                .values()
                .forEach(subscriptionsOfAccount -> notifySubscriberOfChangedTasks(subscriptionsOfAccount, notifySubscribersOfChangedTasksVo));
    }

    private void notifySubscriberOfChangedTasks(List<TaskSubscriptionWithCommunicationPreferencesDto> subscriptionsOfAccount, NotifySubscribersOfChangedTasksVo notifySubscribersOfChangedTasksVo) {
        Set<String> subscribedTaskIds = subscriptionsOfAccount.stream()
                .map(TaskSubscriptionWithCommunicationPreferencesDto::getTaskId)
                .collect(Collectors.toSet());
        List<ChangedTaskDto> changedTasksOfSubscriber = notifySubscribersOfChangedTasksVo.getChangedTasks()
                .stream()
                .filter(changedTask -> subscribedTaskIds.contains(changedTask.getTaskDto().getTaskId()))
                .toList();
        String performingAccountSessionId = notifySubscribersOfChangedTasksVo.getPerformingAccountSessionId();
        if (changedTasksOfSubscriber.size() == 1) {
            notifySubscriberOfOneChangedTask(subscriptionsOfAccount.getFirst(), changedTasksOfSubscriber.getFirst(), performingAccountSessionId);
            return;
        }
        notifySubscriberWithOneSummary(subscriptionsOfAccount.getFirst(), changedTasksOfSubscriber, performingAccountSessionId);
    }

    private void notifySubscriberOfOneChangedTask(TaskSubscriptionWithCommunicationPreferencesDto subscriber, ChangedTaskDto changedTask, String performingAccountSessionId) {
        changedTask.getWorkspaceActivityTypes()
                .stream()
                .map(activityType -> mapToNotifyTaskSubscribersVo(changedTask.getTaskDto(), activityType, performingAccountSessionId))
                .forEach(notifyTaskSubscribersVo -> notifyNowOrSaveAsPending(List.of(subscriber), notifyTaskSubscribersVo));
    }

    private void notifyNowOrSaveAsPending(List<TaskSubscriptionWithCommunicationPreferencesDto> taskSubscribers, NotifyTaskSubscribersVo notifyTaskSubscribersVo) {
        if (WorkspaceActivityType.TASK_NEW_COMMENT.equals(notifyTaskSubscribersVo.getWorkspaceActivityType())) {
            notifySubscribers(taskSubscribers, notifyTaskSubscribersVo);
            return;
        }
        saveAsPendingForReachableSubscribers(taskSubscribers, notifyTaskSubscribersVo);
    }

    private void saveAsPendingForReachableSubscribers(List<TaskSubscriptionWithCommunicationPreferencesDto> taskSubscribers, NotifyTaskSubscribersVo notifyTaskSubscribersVo) {
        List<InitializePendingTaskNotificationVo> initializePendingTaskNotificationVos = taskSubscribers.stream()
                .filter(subscriber -> Boolean.TRUE.equals(subscriber.getHasPushNotificationPermission()) || Boolean.TRUE.equals(subscriber.getHasEmailPermission()))
                .map(subscriber -> pendingTaskNotificationConverter.mapToInitializeVo(subscriber.getAccountId(), notifyTaskSubscribersVo))
                .toList();
        if (!initializePendingTaskNotificationVos.isEmpty()) {
            pendingTaskNotificationOperationService.initializeAll(initializePendingTaskNotificationVos);
        }
    }

    private void notifySubscribers(List<TaskSubscriptionWithCommunicationPreferencesDto> taskSubscribers, NotifyTaskSubscribersVo notifyTaskSubscribersVo) {
        mapAndCreatePushNotification(taskSubscribers, notifyTaskSubscribersVo);
        mapAndCreateGenericMail(notifyTaskSubscribersVo, taskSubscribers);
    }

    private NotifyTaskSubscribersVo mapToNotifyTaskSubscribersVo(TaskDto taskDto, WorkspaceActivityType activityType, String performingAccountSessionId) {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = new NotifyTaskSubscribersVo();
        notifyTaskSubscribersVo.setTaskDto(taskDto);
        notifyTaskSubscribersVo.setWorkspaceActivityType(activityType);
        notifyTaskSubscribersVo.setPerformingAccountSessionId(performingAccountSessionId);
        return notifyTaskSubscribersVo;
    }

    private void notifySubscriberWithOneSummary(TaskSubscriptionWithCommunicationPreferencesDto subscriber, List<ChangedTaskDto> changedTasksOfSubscriber, String performingAccountSessionId) {
        ChangedTasksOfSubscriberVo changedTasksOfSubscriberVo = new ChangedTasksOfSubscriberVo();
        changedTasksOfSubscriberVo.setSubscriber(subscriber);
        changedTasksOfSubscriberVo.setChangedTasks(changedTasksOfSubscriber);
        changedTasksOfSubscriberVo.setPerformingAccountSessionId(performingAccountSessionId);
        if (Boolean.TRUE.equals(subscriber.getHasPushNotificationPermission())) {
            NotificationSendVo notificationSendVo = changedTasksNotificationConverter.mapToNotificationSendVo(changedTasksOfSubscriberVo);
            createPushNotification(notificationSendVo);
        }
        if (Boolean.TRUE.equals(subscriber.getHasEmailPermission())) {
            GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = changedTasksNotificationConverter.mapToMailVo(changedTasksOfSubscriberVo);
            createMail(mailVo);
        }
    }

    private void mapAndCreatePushNotification(List<TaskSubscriptionWithCommunicationPreferencesDto> taskSubscribers, NotifyTaskSubscribersVo notifyTaskSubscribersVo) {
        taskSubscribers.stream()
                .filter(TaskSubscriptionWithCommunicationPreferencesDto::getHasPushNotificationPermission)
                .map(subscription -> taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo))
                .forEach(this::createPushNotification);
    }

    private void createPushNotification(NotificationSendVo notificationSendVo) {
        try {
            log.info("Task activity, reach out via push notification has started. notificationSendVo: {}", notificationSendVo);
            notificationCreateService.create(notificationSendVo);
            log.info("Task activity, reach out via push notification has completed.");
        } catch (Exception e) {
            log.error("Task activity, reach out via push notification has failed. ", e);
        }
    }

    private void mapAndCreateGenericMail(NotifyTaskSubscribersVo notifyTaskSubscribersVo, List<TaskSubscriptionWithCommunicationPreferencesDto> taskSubscribers) {
        taskSubscribers.stream()
                .filter(TaskSubscriptionWithCommunicationPreferencesDto::getHasEmailPermission)
                .map(subscription -> taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscription, notifyTaskSubscribersVo))
                .forEach(this::createMail);
    }

    private void createMail(GenericInfoWithSubInfoMailWithCtaButtonVo genericInfoWithSubInfoMailWithCtaButtonVo) {
        try {
            log.info("Task activity, reach out via email has started. genericInfoWithSubInfoMailWithCtaButtonVo: {}", genericInfoWithSubInfoMailWithCtaButtonVo);
            mailService.sendGenericInfoWithSubInfoWithCtaButtonMail(genericInfoWithSubInfoMailWithCtaButtonVo);
            log.info("Task activity, reach out via email has completed.");
        } catch (Exception e) {
            log.error("Task activity, reach out via email has failed. ", e);
        }
    }
}
