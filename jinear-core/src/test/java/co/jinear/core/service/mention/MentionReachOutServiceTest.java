package co.jinear.core.service.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mention.MentionNotificationConverter;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mention.MentionNotificationVo;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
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

class MentionReachOutServiceTest extends BaseTest {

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
    private MentionNotificationConverter mentionNotificationConverter;

    private MentionReachOutService mentionReachOutService;
    private NotificationSendVo notificationSendVo;

    @BeforeEach
    void setUp() {
        mentionReachOutService = new MentionReachOutService(
                accountRetrieveService,
                accountCommunicationPermissionService,
                notificationCreateService,
                mailService,
                mentionNotificationConverter
        );
        AccountDto mentionedAccount = new AccountDto();
        mentionedAccount.setEmail("bob@jinear.test");
        mentionedAccount.setLocaleType(LocaleType.TR);
        PlainAccountProfileDto mentionedByAccount = new PlainAccountProfileDto();
        mentionedByAccount.setUsername("ada");
        notificationSendVo = new NotificationSendVo();
        when(accountRetrieveService.retrieve(MENTIONED_ACCOUNT_ID)).thenReturn(mentionedAccount);
        when(accountRetrieveService.retrievePlainAccountProfile(MENTIONED_BY_ACCOUNT_ID)).thenReturn(mentionedByAccount);
        when(mentionNotificationConverter.mapToNotificationSendVo(any(MentionNotificationVo.class))).thenReturn(notificationSendVo);
    }

    @Test
    void should_create_a_notification_without_mail_when_push_and_email_are_off() {
        givenPermissions(false, false);
        MentionReachOutVo mentionReachOutVo = buildMentionReachOutVo();

        mentionReachOutService.notifyMentionedAccount(MENTIONED_ACCOUNT_ID, mentionReachOutVo);

        ArgumentCaptor<MentionNotificationVo> voCaptor = ArgumentCaptor.forClass(MentionNotificationVo.class);
        verify(mentionNotificationConverter).mapToNotificationSendVo(voCaptor.capture());
        verify(notificationCreateService).create(notificationSendVo);
        verifyNoInteractions(mailService);
        MentionNotificationVo vo = voCaptor.getValue();
        assertThat(vo.getMentionReachOutVo()).isSameAs(mentionReachOutVo);
        assertThat(vo.getMentionedAccountId()).isEqualTo(MENTIONED_ACCOUNT_ID);
        assertThat(vo.getMentionedAccountEmail()).isEqualTo("bob@jinear.test");
        assertThat(vo.getMentionedAccountLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(vo.getHasPushNotificationPermission()).isFalse();
        assertThat(vo.getMentionedByUsername()).isEqualTo("ada");
    }

    @Test
    void should_still_send_mail_when_the_notification_fails() throws Exception {
        givenPermissions(true, true);
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo();
        when(mentionNotificationConverter.mapToMailVo(any(MentionNotificationVo.class))).thenReturn(mailVo);
        doThrow(new IllegalStateException("push provider is down")).when(notificationCreateService).create(notificationSendVo);

        mentionReachOutService.notifyMentionedAccount(MENTIONED_ACCOUNT_ID, buildMentionReachOutVo());

        verify(mailService).sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);
    }

    private void givenPermissions(boolean email, boolean pushNotification) {
        AccountCommunicationPermissionDto communicationPermission = new AccountCommunicationPermissionDto();
        communicationPermission.setEmail(email);
        communicationPermission.setPushNotification(pushNotification);
        when(accountCommunicationPermissionService.retrieve(MENTIONED_ACCOUNT_ID)).thenReturn(communicationPermission);
    }

    private MentionReachOutVo buildMentionReachOutVo() {
        MentionReachOutVo mentionReachOutVo = new MentionReachOutVo();
        mentionReachOutVo.setSourceType(MentionSourceType.TASK_COMMENT);
        mentionReachOutVo.setMentionedByAccountId(MENTIONED_BY_ACCOUNT_ID);
        mentionReachOutVo.setMentionedBySessionId("session-1");
        return mentionReachOutVo;
    }
}
