package co.jinear.core.service.mention;

import co.jinear.core.converter.mention.TaskMentionNotificationConverter;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.TaskMentionNotificationVo;
import co.jinear.core.model.vo.mention.TaskMentionVo;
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
public class TaskMentionReachOutService {

    private final AccountRetrieveService accountRetrieveService;
    private final AccountCommunicationPermissionService accountCommunicationPermissionService;
    private final NotificationCreateService notificationCreateService;
    private final MailService mailService;
    private final TaskMentionNotificationConverter taskMentionNotificationConverter;

    public void notifyMentionedAccount(String mentionedAccountId, TaskMentionVo taskMentionVo) {
        log.info("Notify mentioned account has started. mentionedAccountId: {}, sourceType: {}, sourceId: {}", mentionedAccountId, taskMentionVo.getSourceType(), taskMentionVo.getSourceId());
        AccountCommunicationPermissionDto communicationPermission = accountCommunicationPermissionService.retrieve(mentionedAccountId);
        TaskMentionNotificationVo taskMentionNotificationVo = buildTaskMentionNotificationVo(mentionedAccountId, taskMentionVo, communicationPermission);
        createNotification(taskMentionNotificationVo);
        if (Boolean.TRUE.equals(communicationPermission.getEmail())) {
            sendMail(taskMentionNotificationVo);
        }
    }

    private void createNotification(TaskMentionNotificationVo taskMentionNotificationVo) {
        try {
            NotificationSendVo notificationSendVo = taskMentionNotificationConverter.mapToNotificationSendVo(taskMentionNotificationVo);
            notificationCreateService.create(notificationSendVo);
            log.info("Task mention, reach out via notification has completed.");
        } catch (Exception e) {
            log.error("Task mention, reach out via notification has failed.", e);
        }
    }

    private void sendMail(TaskMentionNotificationVo taskMentionNotificationVo) {
        try {
            GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = taskMentionNotificationConverter.mapToMailVo(taskMentionNotificationVo);
            mailService.sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
            log.info("Task mention, reach out via email has completed.");
        } catch (Exception e) {
            log.error("Task mention, reach out via email has failed.", e);
        }
    }

    private TaskMentionNotificationVo buildTaskMentionNotificationVo(String mentionedAccountId, TaskMentionVo taskMentionVo, AccountCommunicationPermissionDto communicationPermission) {
        AccountDto mentionedAccount = accountRetrieveService.retrieve(mentionedAccountId);
        String mentionedByUsername = retrieveUsername(taskMentionVo.getMentionedByAccountId());
        TaskMentionNotificationVo taskMentionNotificationVo = new TaskMentionNotificationVo();
        taskMentionNotificationVo.setTaskDto(taskMentionVo.getTaskDto());
        taskMentionNotificationVo.setSourceType(taskMentionVo.getSourceType());
        taskMentionNotificationVo.setMentionedAccountId(mentionedAccountId);
        taskMentionNotificationVo.setMentionedAccountEmail(mentionedAccount.getEmail());
        taskMentionNotificationVo.setMentionedAccountLocaleType(mentionedAccount.getLocaleType());
        taskMentionNotificationVo.setHasPushNotificationPermission(communicationPermission.getPushNotification());
        taskMentionNotificationVo.setMentionedByUsername(mentionedByUsername);
        taskMentionNotificationVo.setMentionedBySessionId(taskMentionVo.getMentionedBySessionId());
        return taskMentionNotificationVo;
    }

    private String retrieveUsername(String accountId) {
        PlainAccountProfileDto account = accountRetrieveService.retrievePlainAccountProfile(accountId);
        return Optional.of(account)
                .map(PlainAccountProfileDto::getUsername)
                .orElse(EMPTY_STRING);
    }
}
