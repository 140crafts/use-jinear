package co.jinear.core.converter.task;

import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.ChangedTasksOfSubscriberVo;
import co.jinear.core.service.mail.LocaleStringService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import static co.jinear.core.model.enumtype.localestring.LocaleStringType.CHANGED_TASKS_NOTIFICATION_CTA_LABEL;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.CHANGED_TASKS_NOTIFICATION_SUBTEXT;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.CHANGED_TASKS_NOTIFICATION_TASK_COUNT;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_GENERIC_ACTIVITY;

@Component
@RequiredArgsConstructor
public class ChangedTasksNotificationConverter {

    private static final int TASK_COUNT_SHOWN_IN_TEXT = 3;
    private static final String SEPARATOR = ", ";
    private static final String MORE_TASKS_SUFFIX = ", ...";
    private static final String TASK_COUNT_ARGUMENT = "${taskCount}";

    private final LocaleStringService localeStringService;
    private final TaskTagConverter taskTagConverter;
    private final TaskListUrlConverter taskListUrlConverter;

    public NotificationSendVo mapToNotificationSendVo(ChangedTasksOfSubscriberVo changedTasksOfSubscriberVo) {
        TaskSubscriptionWithCommunicationPreferencesDto subscriber = changedTasksOfSubscriberVo.getSubscriber();
        List<ChangedTaskDto> changedTasks = changedTasksOfSubscriberVo.getChangedTasks();
        List<TaskDto> taskDtos = changedTasks.stream().map(ChangedTaskDto::getTaskDto).toList();
        String title = retrieveTitle(changedTasks, subscriber.getLocaleType());
        String text = mapToText(taskDtos);
        String launchUrl = taskListUrlConverter.urlOfTaskListWithTasksOfWorkspace(taskDtos);
        String projectIdIfSameForEachTask = projectIdIfSameForEachTask(taskDtos);
        NotificationType notificationType = notificationTypeOf(changedTasks);
        Boolean isSilent = Boolean.FALSE.equals(subscriber.getHasPushNotificationPermission());

        NotificationSendVo notificationSendVo = new NotificationSendVo();
        notificationSendVo.setAccountId(subscriber.getAccountId());
        notificationSendVo.setWorkspaceId(taskDtos.getFirst().getWorkspaceId());
        notificationSendVo.setProjectId(projectIdIfSameForEachTask);
        notificationSendVo.setTitle(title);
        notificationSendVo.setText(text);
        notificationSendVo.setLaunchUrl(launchUrl);
        notificationSendVo.setLocaleType(subscriber.getLocaleType());
        notificationSendVo.setIsSilent(isSilent);
        notificationSendVo.setNotificationType(notificationType);
        notificationSendVo.setSenderSessionId(changedTasksOfSubscriberVo.getPerformingAccountSessionId());
        return notificationSendVo;
    }

    public GenericInfoWithSubInfoMailWithCtaButtonVo mapToMailVo(ChangedTasksOfSubscriberVo changedTasksOfSubscriberVo) {
        TaskSubscriptionWithCommunicationPreferencesDto subscriber = changedTasksOfSubscriberVo.getSubscriber();
        LocaleType localeType = subscriber.getLocaleType();
        List<ChangedTaskDto> changedTasks = changedTasksOfSubscriberVo.getChangedTasks();
        List<TaskDto> taskDtos = changedTasks.stream().map(ChangedTaskDto::getTaskDto).toList();
        String title = retrieveTitle(changedTasks, localeType);
        String text = mapToText(taskDtos);
        String subtext = localeStringService.retrieveLocalString(CHANGED_TASKS_NOTIFICATION_SUBTEXT, localeType);
        String ctaLabel = localeStringService.retrieveLocalString(CHANGED_TASKS_NOTIFICATION_CTA_LABEL, localeType);
        String href = taskListUrlConverter.urlOfTaskListWithTasksOfWorkspace(taskDtos);

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        mailVo.setEmail(subscriber.getEmail());
        mailVo.setPreferredLocale(localeType);
        mailVo.setMailTitle(title);
        mailVo.setMailBodyTitle(title);
        mailVo.setMailBodyText(text);
        mailVo.setMailBodySubtext(subtext);
        mailVo.setHref(href);
        mailVo.setCtaLabel(ctaLabel);
        return mailVo;
    }

    private String retrieveTitle(List<ChangedTaskDto> changedTasks, LocaleType localeType) {
        String titlesOfActivityTypes = distinctActivityTypesOf(changedTasks)
                .stream()
                .map(activityType -> TaskSubscriptionNotificationSendConverter.TITLE_MAP.getOrDefault(activityType, WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_GENERIC_ACTIVITY))
                .map(titleLocaleStringType -> localeStringService.retrieveLocalString(titleLocaleStringType, localeType))
                .collect(Collectors.joining(SEPARATOR));
        String taskCount = localeStringService.retrieveLocalString(CHANGED_TASKS_NOTIFICATION_TASK_COUNT, localeType)
                .replace(TASK_COUNT_ARGUMENT, String.valueOf(changedTasks.size()));
        return titlesOfActivityTypes + " (" + taskCount + ")";
    }

    private String mapToText(List<TaskDto> taskDtos) {
        String firstTasks = taskDtos.stream()
                .limit(TASK_COUNT_SHOWN_IN_TEXT)
                .map(this::mapToTagAndTitle)
                .collect(Collectors.joining(SEPARATOR));
        return taskDtos.size() > TASK_COUNT_SHOWN_IN_TEXT ? firstTasks + MORE_TASKS_SUFFIX : firstTasks;
    }

    private String mapToTagAndTitle(TaskDto taskDto) {
        return "[" + taskTagConverter.retrieveTaskTag(taskDto) + "] " + taskDto.getTitle();
    }

    private String projectIdIfSameForEachTask(List<TaskDto> taskDtos) {
        List<String> projectIds = taskDtos.stream().map(TaskDto::getProjectId).distinct().toList();
        return projectIds.size() == 1 ? projectIds.getFirst() : null;
    }

    private NotificationType notificationTypeOf(List<ChangedTaskDto> changedTasks) {
        List<WorkspaceActivityType> activityTypes = distinctActivityTypesOf(changedTasks);
        if (activityTypes.size() > 1) {
            return NotificationType.WORKSPACE_ACTIVITY;
        }
        return TaskSubscriptionNotificationSendConverter.NOTIFICATION_TYPE_MAP.getOrDefault(activityTypes.getFirst(), NotificationType.WORKSPACE_ACTIVITY);
    }

    private List<WorkspaceActivityType> distinctActivityTypesOf(List<ChangedTaskDto> changedTasks) {
        return changedTasks.stream()
                .map(ChangedTaskDto::getWorkspaceActivityTypes)
                .flatMap(Collection::stream)
                .distinct()
                .toList();
    }
}
