package co.jinear.core.service.mail;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.config.properties.MailProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.vo.mail.AccountEngageMailVo;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailVo;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.mail.LoginMailVo;
import co.jinear.core.model.vo.mail.TaskReminderMailVo;
import co.jinear.core.model.vo.mail.WorkspaceInvitationMailVo;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.nlab.smtp.pool.SmtpConnectionPool;
import org.nlab.smtp.transport.connection.ClosableSmtpConnection;

import java.io.IOException;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MailServiceTest extends BaseTest {

    private static final String EMAIL = "user@jinear.test";
    private static final String SENDER_ADDRESS = "noreply@jinear.test";
    private static final String LOGO_URL = "https://cdn.jinear.test/logo.png";
    private static final String FOOTER_URL = "https://jinear.test";
    private static final String FOOTER_TEXT = "Jinear footer";
    private static final String APP_NAME = "Jinear";
    private static final String EMAIL_CODE = "482913";
    private static final String TOKEN = "reset-token-1";
    private static final String NEW_PASSWORD = "NewPassword12345";
    private static final String PASSWORD_RESET_URL = "https://app.jinear.test/reset-password?token={token}";
    private static final String WORKSPACE_INVITATION_URL = "https://app.jinear.test/invitation?token={token}";
    private static final String TASK_URL = "https://app.jinear.test/{workspaceName}/task/{taskTag}";

    @Mock
    private SmtpConnectionPool smtpConnectionPool;
    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private ClosableSmtpConnection closableSmtpConnection;

    private MailService mailService;

    @BeforeEach
    void setUp() {
        MailProperties mailProperties = new MailProperties();
        mailProperties.setSenderAddress(SENDER_ADDRESS);
        mailProperties.setLogoUrl(LOGO_URL);
        mailProperties.setFooterUrl(FOOTER_URL);
        mailProperties.setFooterText(FOOTER_TEXT);
        mailProperties.setAppName(APP_NAME);
        FeProperties feProperties = new FeProperties();
        feProperties.setPasswordResetUrl(PASSWORD_RESET_URL);
        feProperties.setWorkspaceInvitationUrl(WORKSPACE_INVITATION_URL);
        feProperties.setTaskUrl(TASK_URL);
        mailService = new MailService(
                smtpConnectionPool,
                localeStringService,
                mailProperties,
                feProperties
        );
    }

    @Test
    void should_send_login_mail_with_code_in_subject_and_body() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.TR)).thenReturn("Giris kodu ${code}");
        when(localeStringService.retrieveLocalString(LocaleStringType.LOGIN_MAIL_TEXT, LocaleType.TR)).thenReturn("Kodunuz asagida");

        mailService.sendLoginMail(new LoginMailVo(EMAIL, LocaleType.TR, EMAIL_CODE));

        MimeMessage message = captureSentMessage();
        String content = readContent(message);
        assertThat(message.getSubject()).isEqualTo("Giris kodu " + EMAIL_CODE);
        assertThat(message.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo(EMAIL);
        assertThat(message.getFrom()[0].toString()).isEqualTo(SENDER_ADDRESS);
        assertThat(content).contains("Giris kodu " + EMAIL_CODE, "Kodunuz asagida", EMAIL_CODE, LOGO_URL, FOOTER_URL, FOOTER_TEXT);
        assertThat(content).doesNotContain("${");
        verify(closableSmtpConnection).close();
    }

    @Test
    void should_send_login_mail_in_english_when_locale_is_missing() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.EN)).thenReturn("Login code ${code}");
        when(localeStringService.retrieveLocalString(LocaleStringType.LOGIN_MAIL_TEXT, LocaleType.EN)).thenReturn("Your code is below");

        mailService.sendLoginMail(new LoginMailVo(EMAIL, null, EMAIL_CODE));

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("Login code " + EMAIL_CODE);
    }

    @Test
    void should_send_mail_confirmation_mail_with_code() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.MAIL_CONFIRMATION_TITLE, LocaleType.EN)).thenReturn("Confirm ${code}");
        when(localeStringService.retrieveLocalString(LocaleStringType.MAIL_CONFIRMATION_TEXT, LocaleType.EN)).thenReturn("Confirm your email");

        mailService.sendMailConfirmationMail(new LoginMailVo(EMAIL, LocaleType.EN, EMAIL_CODE));

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("Confirm " + EMAIL_CODE);
        assertThat(readContent(message)).contains("Confirm your email", EMAIL_CODE).doesNotContain("${");
    }

    @Test
    void should_send_reset_password_mail_with_link_to_token() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.PASSWORD_RESET_TITLE, LocaleType.EN)).thenReturn("Reset password");
        when(localeStringService.retrieveLocalString(LocaleStringType.PASSWORD_RESET_TEXT, LocaleType.EN)).thenReturn("Click to reset");
        when(localeStringService.retrieveLocalString(LocaleStringType.PASSWORD_RESET_CTA_LABEL, LocaleType.EN)).thenReturn("Reset");

        mailService.sendResetPasswordMail(new AccountEngageMailVo(EMAIL, LocaleType.EN, TOKEN));

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("Reset password");
        assertThat(readContent(message))
                .contains("https://app.jinear.test/reset-password?token=" + TOKEN, "Click to reset", "Reset")
                .doesNotContain("${");
    }

    @Test
    void should_send_new_password_mail_with_new_password() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.NEW_PASSWORD_TITLE, LocaleType.EN)).thenReturn("New password");
        when(localeStringService.retrieveLocalString(LocaleStringType.NEW_PASSWORD_TEXT, LocaleType.EN)).thenReturn("Your new password");

        mailService.sendNewPasswordMail(new AccountEngageMailVo(EMAIL, LocaleType.EN, NEW_PASSWORD));

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("New password");
        assertThat(readContent(message)).contains(NEW_PASSWORD, "Your new password").doesNotContain("${");
    }

    @Test
    void should_send_generic_mail_with_cta_and_empty_missing_parts() throws Exception {
        givenConnection();
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo(EMAIL, LocaleType.EN, "Delete account", "Body title", "Body text", null, "https://app.jinear.test/delete", "Delete");

        mailService.sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("Delete account");
        assertThat(readContent(message))
                .contains("Body title", "Body text", "https://app.jinear.test/delete", "Delete")
                .doesNotContain("${");
    }

    @Test
    void should_send_generic_mail_with_dollar_signs_and_backslashes_in_texts_taken_literally() throws Exception {
        givenConnection();
        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = new GenericInfoWithSubInfoMailWithCtaButtonVo(EMAIL, LocaleType.EN, "[JIT-7] Pay $5", "Price $1 changed", "[JIT-7] Pay $5 \\ fee", "Sub text", "https://app.jinear.test/task", "Open task");

        mailService.sendGenericInfoWithSubInfoWithCtaButtonMail(mailVo);

        MimeMessage message = captureSentMessage();
        assertThat(readContent(message)).contains("Price $1 changed", "[JIT-7] Pay $5 \\ fee");
    }

    @Test
    void should_send_generic_mail_without_cta() throws Exception {
        givenConnection();
        GenericInfoWithSubInfoMailVo mailVo = new GenericInfoWithSubInfoMailVo(EMAIL, LocaleType.EN, "Info", "Body title", "Body text", "Sub text");

        mailService.sendGenericInfoWithSubInfoMail(mailVo);

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("Info");
        assertThat(readContent(message)).contains("Body title", "Body text", "Sub text").doesNotContain("${");
    }

    @Test
    void should_send_workspace_invitation_mail_with_sender_and_workspace_names_taken_literally() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_INVITATION_TITLE_MAIL, LocaleType.EN)).thenReturn("${fromName} invited you to ${workspaceName}");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_INVITATION_TITLE_BODY, LocaleType.EN)).thenReturn("Join ${workspaceName}");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_INVITATION_TEXT, LocaleType.EN)).thenReturn("Invitation text");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_INVITATION_CTA_LABEL, LocaleType.EN)).thenReturn("Accept");
        WorkspaceInvitationMailVo mailVo = new WorkspaceInvitationMailVo(EMAIL, LocaleType.EN, "Ali $1", "Budget $5", TOKEN);

        mailService.sendWorkspaceInvitationMail(mailVo);

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("Ali $1 invited you to Budget $5");
        assertThat(readContent(message))
                .contains("Join Budget $5", "Invitation text", "Accept", "https://app.jinear.test/invitation?token=" + TOKEN)
                .doesNotContain("${");
    }

    @Test
    void should_send_task_reminder_mail_with_task_link_and_date_in_subject() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TYPE_DUE_DATE, LocaleType.EN)).thenReturn("Due date");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TITLE, LocaleType.EN)).thenReturn("${taskTag} ${taskTitle} ${reminderTypeText}");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TEXT, LocaleType.EN)).thenReturn("Reminder text");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_GO_TO_TASK, LocaleType.EN)).thenReturn("Go to task");
        TaskReminderMailVo mailVo = new TaskReminderMailVo(EMAIL, LocaleType.EN, "task-1", "JIT-7", "Write tests", "Task detail", TaskReminderType.DUE_DATE, "jinear-it", "08.12.2026");

        mailService.sendTaskReminderMail(mailVo);

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("JIT-7 Write tests Due date - 08.12.2026");
        assertThat(readContent(message))
                .contains("https://app.jinear.test/jinear-it/task/JIT-7", "Reminder text", "Go to task", "Task detail")
                .doesNotContain("${");
    }

    @Test
    void should_send_task_reminder_mail_without_a_date_in_subject_when_the_account_has_no_time_zone() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TYPE_DUE_DATE, LocaleType.EN)).thenReturn("Due date");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TITLE, LocaleType.EN)).thenReturn("${taskTag} ${taskTitle} ${reminderTypeText}");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TEXT, LocaleType.EN)).thenReturn("Reminder text");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_GO_TO_TASK, LocaleType.EN)).thenReturn("Go to task");
        TaskReminderMailVo mailVo = new TaskReminderMailVo(EMAIL, LocaleType.EN, "task-1", "JIT-7", "Write tests", "Task detail", TaskReminderType.DUE_DATE, "jinear-it", null);

        mailService.sendTaskReminderMail(mailVo);

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("JIT-7 Write tests Due date");
        assertThat(readContent(message))
                .contains("https://app.jinear.test/jinear-it/task/JIT-7", "Reminder text", "Go to task", "Task detail")
                .doesNotContain("${");
    }

    @Test
    void should_send_task_reminder_mail_with_dollar_signs_and_backslashes_in_task_texts_taken_literally() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TYPE_DUE_DATE, LocaleType.EN)).thenReturn("Due date");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TITLE, LocaleType.EN)).thenReturn("${taskTag} ${taskTitle} ${reminderTypeText}");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TEXT, LocaleType.EN)).thenReturn("Reminder text");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_GO_TO_TASK, LocaleType.EN)).thenReturn("Go to task");
        TaskReminderMailVo mailVo = new TaskReminderMailVo(EMAIL, LocaleType.EN, "task-1", "JIT-7", "Pay $5 \\ fee", "<p>Budget $1</p>", TaskReminderType.DUE_DATE, "jinear-it", "08.12.2026");

        mailService.sendTaskReminderMail(mailVo);

        MimeMessage message = captureSentMessage();
        assertThat(message.getSubject()).isEqualTo("JIT-7 Pay $5 \\ fee Due date - 08.12.2026");
        assertThat(readContent(message)).contains("Pay $5 \\ fee", "<p>Budget $1</p>");
    }

    @Test
    void should_close_connection_when_send_fails() throws Exception {
        givenConnection();
        when(localeStringService.retrieveLocalString(LocaleStringType.NEW_PASSWORD_TITLE, LocaleType.EN)).thenReturn("New password");
        when(localeStringService.retrieveLocalString(LocaleStringType.NEW_PASSWORD_TEXT, LocaleType.EN)).thenReturn("Your new password");
        doThrow(new MessagingException("smtp down")).when(closableSmtpConnection).sendMessage(any(MimeMessage.class));

        assertThatThrownBy(() -> mailService.sendNewPasswordMail(new AccountEngageMailVo(EMAIL, LocaleType.EN, NEW_PASSWORD)))
                .isInstanceOf(MessagingException.class);

        verify(closableSmtpConnection).close();
    }

    private void givenConnection() throws Exception {
        Session session = Session.getInstance(new Properties());
        when(smtpConnectionPool.borrowObject()).thenReturn(closableSmtpConnection);
        when(closableSmtpConnection.getSession()).thenReturn(session);
    }

    private MimeMessage captureSentMessage() throws MessagingException {
        ArgumentCaptor<MimeMessage> messageCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(closableSmtpConnection).sendMessage(messageCaptor.capture());
        return messageCaptor.getValue();
    }

    private String readContent(MimeMessage message) throws IOException, MessagingException {
        return (String) message.getContent();
    }
}
