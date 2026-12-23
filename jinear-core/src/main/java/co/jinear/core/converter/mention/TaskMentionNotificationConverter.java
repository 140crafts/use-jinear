package co.jinear.core.converter.mention;

import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.converter.task.TaskUrlConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.TaskMentionNotificationVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.mail.LocaleStringService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.text.StringSubstitutor;
import org.springframework.stereotype.Component;

import java.util.Map;

import static co.jinear.core.model.enumtype.localestring.LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_COMMENT;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_DESCRIPTION;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL;
import static co.jinear.core.model.enumtype.mention.MentionSourceType.TASK_COMMENT;
import static co.jinear.core.model.enumtype.mention.MentionSourceType.TASK_DESCRIPTION;
import static co.jinear.core.system.NormalizeHelper.SPACE_STRING;

@Component
@RequiredArgsConstructor
public class TaskMentionNotificationConverter {

    private static final Map<MentionSourceType, LocaleStringType> TITLE_MAP = Map.of(
            TASK_DESCRIPTION, TASK_MENTION_NOTIFICATION_TITLE_TASK_DESCRIPTION,
            TASK_COMMENT, TASK_MENTION_NOTIFICATION_TITLE_TASK_COMMENT
    );
    private static final Map<MentionSourceType, NotificationType> NOTIFICATION_TYPE_MAP = Map.of(
            TASK_DESCRIPTION, NotificationType.TASK_DESCRIPTION_MENTION,
            TASK_COMMENT, NotificationType.TASK_COMMENT_MENTION
    );
    private static final String MENTIONED_BY_USERNAME_TITLE_ARGUMENT = "mentionedByUsername";
    private static final String TEXT = "[%s] %s";

    private final LocaleStringService localeStringService;
    private final TaskTagConverter taskTagConverter;
    private final TaskUrlConverter taskUrlConverter;

    public NotificationSendVo mapToNotificationSendVo(TaskMentionNotificationVo taskMentionNotificationVo) {
        TaskDto taskDto = taskMentionNotificationVo.getTaskDto();
        String taskTag = taskTagConverter.retrieveTaskTag(taskDto);
        String title = retrieveTitle(taskMentionNotificationVo);
        String text = retrieveText(taskDto, taskTag);
        String launchUrl = taskUrlConverter.taskUrl(taskDto);
        Boolean isSilent = Boolean.FALSE.equals(taskMentionNotificationVo.getHasPushNotificationPermission());
        NotificationType notificationType = NOTIFICATION_TYPE_MAP.get(taskMentionNotificationVo.getSourceType());

        NotificationSendVo notificationSendVo = new NotificationSendVo();
        notificationSendVo.setAccountId(taskMentionNotificationVo.getMentionedAccountId());
        notificationSendVo.setWorkspaceId(taskDto.getWorkspaceId());
        notificationSendVo.setTeamId(taskDto.getTeamId());
        notificationSendVo.setTaskId(taskDto.getTaskId());
        notificationSendVo.setTaskTag(taskTag);
        notificationSendVo.setTitle(title);
        notificationSendVo.setText(text);
        notificationSendVo.setLaunchUrl(launchUrl);
        notificationSendVo.setLocaleType(taskMentionNotificationVo.getMentionedAccountLocaleType());
        notificationSendVo.setIsSilent(isSilent);
        notificationSendVo.setNotificationType(notificationType);
        notificationSendVo.setRelatedTaskTag(taskTag);
        notificationSendVo.setSenderSessionId(taskMentionNotificationVo.getMentionedBySessionId());
        return notificationSendVo;
    }

    public GenericInfoWithSubInfoMailWithCtaButtonVo mapToMailVo(TaskMentionNotificationVo taskMentionNotificationVo) {
        TaskDto taskDto = taskMentionNotificationVo.getTaskDto();
        String taskTag = taskTagConverter.retrieveTaskTag(taskDto);
        String title = retrieveTitle(taskMentionNotificationVo);
        String text = retrieveText(taskDto, taskTag);
        String href = taskUrlConverter.taskUrl(taskDto);
        String subtext = localeStringService.retrieveLocalString(WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL, taskMentionNotificationVo.getMentionedAccountLocaleType());
        String ctaLabel = localeStringService.retrieveLocalString(WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL, taskMentionNotificationVo.getMentionedAccountLocaleType());

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        mailVo.setEmail(taskMentionNotificationVo.getMentionedAccountEmail());
        mailVo.setPreferredLocale(taskMentionNotificationVo.getMentionedAccountLocaleType());
        mailVo.setMailTitle(text + SPACE_STRING + title);
        mailVo.setMailBodyTitle(title);
        mailVo.setMailBodyText(text);
        mailVo.setMailBodySubtext(subtext);
        mailVo.setHref(href);
        mailVo.setCtaLabel(ctaLabel);
        return mailVo;
    }

    private String retrieveTitle(TaskMentionNotificationVo taskMentionNotificationVo) {
        LocaleStringType titleLocaleStringType = TITLE_MAP.get(taskMentionNotificationVo.getSourceType());
        String titleTemplate = localeStringService.retrieveLocalString(titleLocaleStringType, taskMentionNotificationVo.getMentionedAccountLocaleType());
        Map<String, String> titleArguments = Map.of(MENTIONED_BY_USERNAME_TITLE_ARGUMENT, taskMentionNotificationVo.getMentionedByUsername());
        StringSubstitutor titleSubstitutorThatLeavesUserTextAsItIs = new StringSubstitutor(titleArguments);
        titleSubstitutorThatLeavesUserTextAsItIs.setDisableSubstitutionInValues(true);
        return titleSubstitutorThatLeavesUserTextAsItIs.replace(titleTemplate);
    }

    private String retrieveText(TaskDto taskDto, String taskTag) {
        return TEXT.formatted(taskTag, taskDto.getTitle());
    }
}
