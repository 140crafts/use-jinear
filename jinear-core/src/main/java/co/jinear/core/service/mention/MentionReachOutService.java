package co.jinear.core.service.mention;

import co.jinear.core.converter.mention.MentionNotificationConverter;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.MentionNotificationVo;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.account.AccountCommunicationPermissionService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.notification.NotificationCreateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static co.jinear.core.system.NormalizeHelper.EMPTY_STRING;

@Slf4j
@Service
@RequiredArgsConstructor
public class MentionReachOutService {

    private final AccountRetrieveService accountRetrieveService;
    private final AccountCommunicationPermissionService accountCommunicationPermissionService;
    private final NotificationCreateService notificationCreateService;
    private final MailService mailService;
    private final MentionNotificationConverter mentionNotificationConverter;

    public void notifyMentionedAccount(String mentionedAccountId, MentionReachOutVo mentionReachOutVo) {
        log.info("Notify mentioned account has started. mentionedAccountId: {}, sourceType: {}", mentionedAccountId, mentionReachOutVo.getSourceType());
        AccountCommunicationPermissionDto communicationPermission = accountCommunicationPermissionService.retrieve(mentionedAccountId);
        MentionNotificationVo mentionNotificationVo = buildMentionNotificationVo(mentionedAccountId, mentionReachOutVo, communicationPermission);
        createNotification(mentionNotificationVo);
        if (Boolean.TRUE.equals(communicationPermission.getEmail())) {
            sendMail(mentionNotificationVo);
        }
    }

    private void createNotification(MentionNotificationVo mentionNotificationVo) {
        try {
            NotificationSendVo notificationSendVo = mentionNotificationConverter.mapToNotificationSendVo(mentionNotificationVo);
            notificationCreateService.create(notificationSendVo);
            log.info("Mention, reach out via notification has completed.");
        } catch (Exception e) {
            log.error("Mention, reach out via notification has failed.", e);
        }
    }

    private void sendMail(MentionNotificationVo mentionNotificationVo) {
        try {
            GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = mentionNotificationConverter.mapToMailVo(mentionNotificationVo);
            mailService.sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
            log.info("Mention, reach out via email has completed.");
        } catch (Exception e) {
            log.error("Mention, reach out via email has failed.", e);
        }
    }

    private MentionNotificationVo buildMentionNotificationVo(String mentionedAccountId, MentionReachOutVo mentionReachOutVo, AccountCommunicationPermissionDto communicationPermission) {
        AccountDto mentionedAccount = accountRetrieveService.retrieve(mentionedAccountId);
        String mentionedByUsername = retrieveUsername(mentionReachOutVo.getMentionedByAccountId());
        MentionNotificationVo mentionNotificationVo = new MentionNotificationVo();
        mentionNotificationVo.setMentionReachOutVo(mentionReachOutVo);
        mentionNotificationVo.setMentionedAccountId(mentionedAccountId);
        mentionNotificationVo.setMentionedAccountEmail(mentionedAccount.getEmail());
        mentionNotificationVo.setMentionedAccountLocaleType(mentionedAccount.getLocaleType());
        mentionNotificationVo.setHasPushNotificationPermission(communicationPermission.getPushNotification());
        mentionNotificationVo.setMentionedByUsername(mentionedByUsername);
        return mentionNotificationVo;
    }

    private String retrieveUsername(String accountId) {
        PlainAccountProfileDto account = accountRetrieveService.retrievePlainAccountProfile(accountId);
        return Optional.of(account)
                .map(PlainAccountProfileDto::getUsername)
                .orElse(EMPTY_STRING);
    }
}
