package co.jinear.core.converter.task;

import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

import static co.jinear.core.system.NormalizeHelper.SPACE_STRING;

@Component
@RequiredArgsConstructor
public class CombinedTaskChangesNotificationConverter {

    private static final int NOTIFICATION_TITLE_MAX_LENGTH = 255;
    private static final String SEPARATOR = ", ";

    private final TaskSubscriptionNotificationSendConverter taskSubscriptionNotificationSendConverter;
    private final TaskSubscriptionMailSendConverter taskSubscriptionMailSendConverter;

    public NotificationSendVo mapToNotificationSendVo(TaskSubscriptionWithCommunicationPreferencesDto subscriber, List<NotifyTaskSubscribersVo> changesOfTask) {
        List<NotificationSendVo> notificationOfEachChange = changesOfTask.stream()
                .map(change -> taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscriber, change))
                .toList();
        List<String> titles = notificationOfEachChange.stream().map(NotificationSendVo::getTitle).toList();
        String combinedTitle = StringUtils.abbreviate(joinDistinct(titles), NOTIFICATION_TITLE_MAX_LENGTH);

        NotificationSendVo combinedNotification = notificationOfEachChange.getLast();
        combinedNotification.setTitle(combinedTitle);
        combinedNotification.setNotificationType(combinedNotificationTypeOf(notificationOfEachChange));
        combinedNotification.setSenderSessionId(senderSessionIdIfSameForEachChange(notificationOfEachChange));
        return combinedNotification;
    }

    public GenericInfoWithSubInfoMailWithCtaButtonVo mapToMailVo(TaskSubscriptionWithCommunicationPreferencesDto subscriber, List<NotifyTaskSubscribersVo> changesOfTask) {
        List<GenericInfoWithSubInfoMailWithCtaButtonVo> mailOfEachChange = changesOfTask.stream()
                .map(change -> taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscriber, change))
                .toList();
        List<String> bodyTitles = mailOfEachChange.stream().map(GenericInfoWithSubInfoMailWithCtaButtonVo::getMailBodyTitle).toList();
        String combinedBodyTitle = joinDistinct(bodyTitles);

        GenericInfoWithSubInfoMailWithCtaButtonVo combinedMail = mailOfEachChange.getLast();
        combinedMail.setMailTitle(combinedMail.getMailBodyText() + SPACE_STRING + combinedBodyTitle);
        combinedMail.setMailBodyTitle(combinedBodyTitle);
        return combinedMail;
    }

    private String joinDistinct(List<String> titles) {
        return titles.stream()
                .distinct()
                .collect(Collectors.joining(SEPARATOR));
    }

    private NotificationType combinedNotificationTypeOf(List<NotificationSendVo> notificationOfEachChange) {
        List<NotificationType> notificationTypes = notificationOfEachChange.stream()
                .map(NotificationSendVo::getNotificationType)
                .distinct()
                .toList();
        if (notificationTypes.contains(NotificationType.TASK_INITIALIZED)) {
            return NotificationType.TASK_INITIALIZED;
        }
        return notificationTypes.size() == 1 ? notificationTypes.getFirst() : NotificationType.WORKSPACE_ACTIVITY;
    }

    private String senderSessionIdIfSameForEachChange(List<NotificationSendVo> notificationOfEachChange) {
        List<String> senderSessionIds = notificationOfEachChange.stream()
                .map(NotificationSendVo::getSenderSessionId)
                .distinct()
                .toList();
        return senderSessionIds.size() == 1 ? senderSessionIds.getFirst() : null;
    }
}
