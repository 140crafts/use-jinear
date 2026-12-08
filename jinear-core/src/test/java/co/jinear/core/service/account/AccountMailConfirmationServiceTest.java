package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.auth.BadCredentialsException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.mail.LoginMailVo;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.token.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountMailConfirmationServiceTest extends BaseTest {

    private static final String EMAIL = "user@example.com";
    private static final String ACCOUNT_ID = "account-1";
    private static final String TOKEN_ID = "token-1";
    private static final String CODE = "123456";
    private static final String WRONG_CODE = "000000";
    private static final String PASSWORD = "password-1";
    private static final String INVALID_CODE_KEY = "account.confirm-email-code-invalid";
    private static final String COOLDOWN_KEY = "account.confirm-email-mail-cooldown";
    private static final String ALREADY_CONFIRMED_KEY = "account.email-already-confirmed";
    private static final Long EMAIL_CONFIRM_TTL = 30L * 60 * 1000;
    private static final String EMAIL_CODE_PATTERN = "\\d{6}";

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountUpdateService accountUpdateService;
    @Mock
    private TokenService tokenService;
    @Mock
    private MailService mailService;
    @Mock
    private AccountLockService accountLockService;
    @Mock
    private AccountPasswordService accountPasswordService;

    private AccountMailConfirmationService accountMailConfirmationService;

    @BeforeEach
    void setUp() {
        accountMailConfirmationService = new AccountMailConfirmationService(
                accountRetrieveService,
                accountUpdateService,
                tokenService,
                mailService,
                accountLockService,
                accountPasswordService
        );
    }

    @Test
    void should_send_same_code_again_when_live_code_exists() throws Exception {
        givenAccount(Boolean.FALSE);
        givenActiveToken();

        accountMailConfirmationService.sendConfirmEmailMail(ACCOUNT_ID, LocaleType.EN);

        verify(accountLockService).startConfirmEmailMailCooldown(ACCOUNT_ID);
        verify(tokenService, never()).generateToken(any(GenerateTokenVo.class));
        verify(tokenService, never()).passivizeToken(anyString(), anyString(), any(PassiveReason.class));
        ArgumentCaptor<LoginMailVo> mailCaptor = ArgumentCaptor.forClass(LoginMailVo.class);
        verify(mailService).sendMailConfirmationMail(mailCaptor.capture());
        assertThat(mailCaptor.getValue().getEmailCode()).isEqualTo(CODE);
    }

    @Test
    void should_make_new_six_digit_code_when_there_is_no_live_code() throws Exception {
        givenAccount(Boolean.FALSE);
        when(tokenService.retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.CONFIRM_EMAIL)).thenReturn(Optional.empty());
        when(tokenService.generateToken(any(GenerateTokenVo.class))).thenReturn(buildTokenDto());

        accountMailConfirmationService.sendConfirmEmailMail(ACCOUNT_ID, LocaleType.TR);

        ArgumentCaptor<GenerateTokenVo> tokenCaptor = ArgumentCaptor.forClass(GenerateTokenVo.class);
        ArgumentCaptor<LoginMailVo> mailCaptor = ArgumentCaptor.forClass(LoginMailVo.class);
        InOrder inOrder = Mockito.inOrder(accountLockService, tokenService, mailService);
        inOrder.verify(accountLockService).startConfirmEmailMailCooldown(ACCOUNT_ID);
        inOrder.verify(tokenService).retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.CONFIRM_EMAIL);
        inOrder.verify(tokenService).generateToken(tokenCaptor.capture());
        inOrder.verify(mailService).sendMailConfirmationMail(mailCaptor.capture());
        inOrder.verifyNoMoreInteractions();
        GenerateTokenVo generateTokenVo = tokenCaptor.getValue();
        assertThat(generateTokenVo.getRelatedObject()).isEqualTo(ACCOUNT_ID);
        assertThat(generateTokenVo.getTokenType()).isEqualTo(TokenType.CONFIRM_EMAIL);
        assertThat(generateTokenVo.getCommonToken()).matches(EMAIL_CODE_PATTERN);
        assertThat(generateTokenVo.getUniqueToken()).isNotBlank();
        assertThat(generateTokenVo.getTtl()).isEqualTo(EMAIL_CONFIRM_TTL);
        LoginMailVo loginMailVo = mailCaptor.getValue();
        assertThat(loginMailVo.getEmail()).isEqualTo(EMAIL);
        assertThat(loginMailVo.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(loginMailVo.getEmailCode()).isEqualTo(CODE);
    }

    @Test
    void should_make_no_code_and_send_no_mail_during_cooldown() {
        givenAccount(Boolean.FALSE);
        doThrow(new BusinessException(COOLDOWN_KEY)).when(accountLockService).startConfirmEmailMailCooldown(ACCOUNT_ID);

        assertThatThrownBy(() -> accountMailConfirmationService.sendConfirmEmailMail(ACCOUNT_ID, LocaleType.EN))
                .isInstanceOf(BusinessException.class)
                .hasMessage(COOLDOWN_KEY);

        verifyNoInteractions(tokenService, mailService);
    }

    @Test
    void should_reject_mail_before_cooldown_when_email_is_already_confirmed() {
        givenAccount(Boolean.TRUE);

        assertThatThrownBy(() -> accountMailConfirmationService.sendConfirmEmailMail(ACCOUNT_ID, LocaleType.EN))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ALREADY_CONFIRMED_KEY);

        verifyNoInteractions(accountLockService, tokenService, mailService);
    }

    @Test
    void should_not_throw_exception_when_confirmation_mail_cannot_be_sent() throws Exception {
        givenAccount(Boolean.FALSE);
        givenActiveToken();
        doThrow(new RuntimeException("smtp down")).when(mailService).sendMailConfirmationMail(any(LoginMailVo.class));

        assertThatCode(() -> accountMailConfirmationService.sendConfirmEmailMail(ACCOUNT_ID, LocaleType.EN))
                .doesNotThrowAnyException();
    }

    @Test
    void should_resend_confirmation_mail_to_account_found_by_email() throws Exception {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(buildAccountDto(Boolean.FALSE)));
        givenAccount(Boolean.FALSE);
        givenActiveToken();

        accountMailConfirmationService.resendConfirmEmailMail(EMAIL, LocaleType.TR);

        verify(accountLockService).startConfirmEmailMailCooldown(ACCOUNT_ID);
        ArgumentCaptor<LoginMailVo> mailCaptor = ArgumentCaptor.forClass(LoginMailVo.class);
        verify(mailService).sendMailConfirmationMail(mailCaptor.capture());
        assertThat(mailCaptor.getValue().getPreferredLocale()).isEqualTo(LocaleType.TR);
    }

    @Test
    void should_charge_correct_code_then_confirm_email_and_use_code() {
        givenAccountFoundByEmail();
        givenActiveToken();

        accountMailConfirmationService.confirmEmail(EMAIL, PASSWORD, CODE);

        InOrder inOrder = Mockito.inOrder(accountPasswordService, tokenService, accountUpdateService);
        inOrder.verify(accountPasswordService).validatePassword(ACCOUNT_ID, PASSWORD);
        inOrder.verify(tokenService).retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.CONFIRM_EMAIL);
        inOrder.verify(tokenService).chargeAttempt(TOKEN_ID);
        inOrder.verify(accountUpdateService).updateEmailConfirmed(ACCOUNT_ID, Boolean.TRUE);
        inOrder.verify(tokenService).passivizeToken(TOKEN_ID, ACCOUNT_ID, PassiveReason.USER_ACTION);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_charge_and_reject_wrong_code() {
        givenAccountFoundByEmail();
        givenActiveToken();

        assertThatThrownBy(() -> accountMailConfirmationService.confirmEmail(EMAIL, PASSWORD, WRONG_CODE))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CODE_KEY);

        verify(tokenService).chargeAttempt(TOKEN_ID);
        verify(tokenService, never()).passivizeToken(anyString(), anyString(), any(PassiveReason.class));
        verifyNoInteractions(accountUpdateService);
    }

    @Test
    void should_give_wrong_password_the_same_error_as_wrong_code_before_attempt_is_charged() {
        givenAccountFoundByEmail();
        doThrow(new BadCredentialsException()).when(accountPasswordService).validatePassword(ACCOUNT_ID, PASSWORD);

        assertThatThrownBy(() -> accountMailConfirmationService.confirmEmail(EMAIL, PASSWORD, CODE))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CODE_KEY);

        verifyNoInteractions(tokenService, accountUpdateService);
    }

    @Test
    void should_give_unknown_email_the_same_error_as_wrong_code() {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountMailConfirmationService.confirmEmail(EMAIL, PASSWORD, CODE))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CODE_KEY);

        verifyNoInteractions(accountPasswordService, tokenService, accountUpdateService);
    }

    @Test
    void should_reject_account_without_active_code() {
        givenAccountFoundByEmail();
        when(tokenService.retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.CONFIRM_EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountMailConfirmationService.confirmEmail(EMAIL, PASSWORD, CODE))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CODE_KEY);

        verify(tokenService, never()).chargeAttempt(anyString());
        verifyNoInteractions(accountUpdateService);
    }

    private void givenAccount(Boolean emailConfirmed) {
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto(emailConfirmed));
    }

    private void givenAccountFoundByEmail() {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(buildAccountDto(Boolean.FALSE)));
    }

    private void givenActiveToken() {
        when(tokenService.retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.CONFIRM_EMAIL)).thenReturn(Optional.of(buildTokenDto()));
    }

    private AccountDto buildAccountDto(Boolean emailConfirmed) {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setEmail(EMAIL);
        accountDto.setEmailConfirmed(emailConfirmed);
        return accountDto;
    }

    private TokenDto buildTokenDto() {
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(TOKEN_ID);
        tokenDto.setRelatedObject(ACCOUNT_ID);
        tokenDto.setCommonToken(CODE);
        return tokenDto;
    }
}
