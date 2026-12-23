package co.jinear.core.service.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mention.TaskMentionNotificationConverter;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.TaskMentionNotificationVo;
import co.jinear.core.model.vo.mention.TaskMentionVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.account.AccountCommunicationPermissionService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.notification.NotificationCreateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskMentionReachOutServiceTest extends BaseTest {

    private static final String MENTIONED_ACCOUNT_ID = "account-bob";
    private static final String MENTIONED_BY_ACCOUNT_ID = "account-ada";

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountCommunicationPermissionService accountCommunicationPermissionService;
    @Mock
    private NotificationCreateService notificationCreateService;
    @Mock
    private MailService mailService;
    @Mock
    private TaskMentionNotificationConverter taskMentionNotificationConverter;

    private TaskMentionReachOutService taskMentionReachOutService;
    private NotificationSendVo notificationSendVo;

    @BeforeEach
    void setUp() {
        taskMentionReachOutService = new TaskMentionReachOutService(
                accountRetrieveService,
                accountCommunicationPermissionService,
                notificationCreateService,
                mailService,
                taskMentionNotificationConverter
        );
        AccountDto mentionedAccount = new AccountDto();
        mentionedAccount.setEmail("bob@jinear.test");
        mentionedAccount.setLocaleType(LocaleType.TR);
        PlainAccountProfileDto mentionedByAccount = new PlainAccountProfileDto();
        mentionedByAccount.setUsername("ada");
        notificationSendVo = new NotificationSendVo();
        when(accountRetrieveService.retrieve(MENTIONED_ACCOUNT_ID)).thenReturn(mentionedAccount);
        when(accountRetrieveService.retrievePlainAccountProfile(MENTIONED_BY_ACCOUNT_ID)).thenReturn(mentionedByAccount);
        when(taskMentionNotificationConverter.mapToNotificationSendVo(any(TaskMentionNotificationVo.class))).thenReturn(notificationSendVo);
    }

    @Test
    void should_create_a_notification_without_mail_when_push_and_email_are_off() {
        givenPermissions(false, false);
        TaskMentionVo taskMentionVo = buildTaskMentionVo();

        taskMentionReachOutService.notifyMentionedAccount(MENTIONED_ACCOUNT_ID, taskMentionVo);

        ArgumentCaptor<TaskMentionNotificationVo> voCaptor = ArgumentCaptor.forClass(TaskMentionNotificationVo.class);
        verify(taskMentionNotificationConverter).mapToNotificationSendVo(voCaptor.capture());
        verify(notificationCreateService).create(notificationSendVo);
        verifyNoInteractions(mailService);
        TaskMentionNotificationVo vo = voCaptor.getValue();
        assertThat(vo.getTaskDto()).isSameAs(taskMentionVo.getTaskDto());
        assertThat(vo.getSourceType()).isEqualTo(MentionSourceType.TASK_COMMENT);
        assertThat(vo.getMentionedAccountId()).isEqualTo(MENTIONED_ACCOUNT_ID);
        assertThat(vo.getMentionedAccountEmail()).isEqualTo("bob@jinear.test");
        assertThat(vo.getMentionedAccountLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(vo.getHasPushNotificationPermission()).isFalse();
        assertThat(vo.getMentionedByUsername()).isEqualTo("ada");
        assertThat(vo.getMentionedBySessionId()).isEqualTo("session-1");
    }

    @Test
    void should_still_send_mail_when_the_notification_fails() throws Exception {
        givenPermissions(true, true);
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        when(taskMentionNotificationConverter.mapToMailVo(any(TaskMentionNotificationVo.class))).thenReturn(mailVo);
        doThrow(new IllegalStateException("push provider is down")).when(notificationCreateService).create(notificationSendVo);

        taskMentionReachOutService.notifyMentionedAccount(MENTIONED_ACCOUNT_ID, buildTaskMentionVo());

        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
    }

    private void givenPermissions(boolean email, boolean pushNotification) {
        AccountCommunicationPermissionDto communicationPermission = new AccountCommunicationPermissionDto();
        communicationPermission.setEmail(email);
        communicationPermission.setPushNotification(pushNotification);
        when(accountCommunicationPermissionService.retrieve(MENTIONED_ACCOUNT_ID)).thenReturn(communicationPermission);
    }

    private TaskMentionVo buildTaskMentionVo() {
        TaskMentionVo taskMentionVo = new TaskMentionVo();
        taskMentionVo.setTaskDto(new TaskDto());
        taskMentionVo.setSourceType(MentionSourceType.TASK_COMMENT);
        taskMentionVo.setSourceId("comment-1");
        taskMentionVo.setMentionedByAccountId(MENTIONED_BY_ACCOUNT_ID);
        taskMentionVo.setMentionedBySessionId("session-1");
        return taskMentionVo;
    }
}
