package co.jinear.core.converter.mention;

import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.MentionNotificationVo;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.mail.LocaleStringService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringSubstitutor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

import static co.jinear.core.model.enumtype.localestring.LocaleStringType.NOTE_MENTION_NOTIFICATION_CTA_LABEL;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.NOTE_MENTION_NOTIFICATION_SUBTEXT;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.NOTE_MENTION_NOTIFICATION_TITLE;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.NOTE_MENTION_NOTIFICATION_UNTITLED_NOTE;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_COMMENT;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.TASK_MENTION_NOTIFICATION_TITLE_TASK_DESCRIPTION;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL;
import static co.jinear.core.model.enumtype.localestring.LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL;
import static co.jinear.core.model.enumtype.mention.MentionSourceType.NOTE;
import static co.jinear.core.model.enumtype.mention.MentionSourceType.TASK_COMMENT;
import static co.jinear.core.model.enumtype.mention.MentionSourceType.TASK_DESCRIPTION;
import static co.jinear.core.system.NormalizeHelper.SPACE_STRING;

@Component
@RequiredArgsConstructor
public class MentionNotificationConverter {

    private static final Map<MentionSourceType, LocaleStringType> TITLE_MAP = Map.of(
            TASK_DESCRIPTION, TASK_MENTION_NOTIFICATION_TITLE_TASK_DESCRIPTION,
            TASK_COMMENT, TASK_MENTION_NOTIFICATION_TITLE_TASK_COMMENT,
            NOTE, NOTE_MENTION_NOTIFICATION_TITLE
    );
    private static final Map<MentionSourceType, NotificationType> NOTIFICATION_TYPE_MAP = Map.of(
            TASK_DESCRIPTION, NotificationType.TASK_DESCRIPTION_MENTION,
            TASK_COMMENT, NotificationType.TASK_COMMENT_MENTION,
            NOTE, NotificationType.NOTE_MENTION
    );
    private static final Map<MentionSourceType, LocaleStringType> MAIL_SUBTEXT_MAP = Map.of(
            TASK_DESCRIPTION, WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL,
            TASK_COMMENT, WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL,
            NOTE, NOTE_MENTION_NOTIFICATION_SUBTEXT
    );
    private static final Map<MentionSourceType, LocaleStringType> MAIL_CTA_LABEL_MAP = Map.of(
            TASK_DESCRIPTION, WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL,
            TASK_COMMENT, WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL,
            NOTE, NOTE_MENTION_NOTIFICATION_CTA_LABEL
    );
    private static final String MENTIONED_BY_USERNAME_TITLE_ARGUMENT = "mentionedByUsername";

    private final LocaleStringService localeStringService;

    public NotificationSendVo mapToNotificationSendVo(MentionNotificationVo mentionNotificationVo) {
        MentionReachOutVo mentionReachOutVo = mentionNotificationVo.getMentionReachOutVo();
        String title = retrieveTitle(mentionNotificationVo);
        String text = retrieveText(mentionNotificationVo);
        Boolean isSilent = Boolean.FALSE.equals(mentionNotificationVo.getHasPushNotificationPermission());
        NotificationType notificationType = NOTIFICATION_TYPE_MAP.get(mentionReachOutVo.getSourceType());

        NotificationSendVo notificationSendVo = new NotificationSendVo();
        notificationSendVo.setAccountId(mentionNotificationVo.getMentionedAccountId());
        notificationSendVo.setWorkspaceId(mentionReachOutVo.getWorkspaceId());
        notificationSendVo.setProjectId(mentionReachOutVo.getProjectId());
        notificationSendVo.setTaskId(mentionReachOutVo.getTaskId());
        notificationSendVo.setTaskTag(mentionReachOutVo.getTaskTag());
        notificationSendVo.setTitle(title);
        notificationSendVo.setText(text);
        notificationSendVo.setLaunchUrl(mentionReachOutVo.getUrl());
        notificationSendVo.setLocaleType(mentionNotificationVo.getMentionedAccountLocaleType());
        notificationSendVo.setIsSilent(isSilent);
        notificationSendVo.setNotificationType(notificationType);
        notificationSendVo.setRelatedTaskTag(mentionReachOutVo.getTaskTag());
        notificationSendVo.setSenderSessionId(mentionReachOutVo.getMentionedBySessionId());
        return notificationSendVo;
    }

    public GenericInfoWithSubInfoMailWithCtaButtonVo mapToMailVo(MentionNotificationVo mentionNotificationVo) {
        MentionReachOutVo mentionReachOutVo = mentionNotificationVo.getMentionReachOutVo();
        LocaleType localeType = mentionNotificationVo.getMentionedAccountLocaleType();
        LocaleStringType subtextLocaleStringType = MAIL_SUBTEXT_MAP.get(mentionReachOutVo.getSourceType());
        LocaleStringType ctaLabelLocaleStringType = MAIL_CTA_LABEL_MAP.get(mentionReachOutVo.getSourceType());
        String title = retrieveTitle(mentionNotificationVo);
        String text = retrieveText(mentionNotificationVo);
        String subtext = localeStringService.retrieveLocalString(subtextLocaleStringType, localeType);
        String ctaLabel = localeStringService.retrieveLocalString(ctaLabelLocaleStringType, localeType);

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        mailVo.setEmail(mentionNotificationVo.getMentionedAccountEmail());
        mailVo.setPreferredLocale(localeType);
        mailVo.setMailTitle(text + SPACE_STRING + title);
        mailVo.setMailBodyTitle(title);
        mailVo.setMailBodyText(text);
        mailVo.setMailBodySubtext(subtext);
        mailVo.setHref(mentionReachOutVo.getUrl());
        mailVo.setCtaLabel(ctaLabel);
        return mailVo;
    }

    private String retrieveTitle(MentionNotificationVo mentionNotificationVo) {
        LocaleStringType titleLocaleStringType = TITLE_MAP.get(mentionNotificationVo.getMentionReachOutVo().getSourceType());
        String titleTemplate = localeStringService.retrieveLocalString(titleLocaleStringType, mentionNotificationVo.getMentionedAccountLocaleType());
        Map<String, String> titleArguments = Map.of(MENTIONED_BY_USERNAME_TITLE_ARGUMENT, mentionNotificationVo.getMentionedByUsername());
        StringSubstitutor titleSubstitutorThatLeavesUserTextAsItIs = new StringSubstitutor(titleArguments);
        titleSubstitutorThatLeavesUserTextAsItIs.setDisableSubstitutionInValues(true);
        return titleSubstitutorThatLeavesUserTextAsItIs.replace(titleTemplate);
    }

    private String retrieveText(MentionNotificationVo mentionNotificationVo) {
        return Optional.of(mentionNotificationVo)
                .map(MentionNotificationVo::getMentionReachOutVo)
                .map(MentionReachOutVo::getText)
                .filter(StringUtils::isNotBlank)
                .orElseGet(() -> localeStringService.retrieveLocalString(NOTE_MENTION_NOTIFICATION_UNTITLED_NOTE, mentionNotificationVo.getMentionedAccountLocaleType()));
    }
}
