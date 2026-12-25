package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.account.password.AccountPasswordVo;
import co.jinear.core.model.vo.account.password.InitializeResetPasswordVo;
import co.jinear.core.model.vo.mail.AccountEngageMailVo;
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

class AccountPasswordResetServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String EMAIL = "user@jinear.test";
    private static final String TOKEN_ID = "token-1";
    private static final String RESET_TOKEN = "reset-token-1";
    private static final Long RESET_PASSWORD_TTL = 30L * 60 * 1000;

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountPasswordService accountPasswordService;
    @Mock
    private TokenService tokenService;
    @Mock
    private MailService mailService;
    @Mock
    private AccountLockService accountLockService;
    @Mock
    private AccountUpdateService accountUpdateService;

    private AccountPasswordResetService accountPasswordResetService;

    @BeforeEach
    void setUp() {
        accountPasswordResetService = new AccountPasswordResetService(
                accountRetrieveService,
                accountPasswordService,
                tokenService,
                mailService,
                accountLockService,
                accountUpdateService
        );
    }

    @Test
    void should_send_reset_mail_with_live_token_when_it_exists() throws Exception {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(buildAccountDto()));
        when(tokenService.retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.RESET_PASSWORD)).thenReturn(Optional.of(buildTokenDto()));

        accountPasswordResetService.sendResetPasswordMail(buildInitializeResetPasswordVo());

        verify(tokenService, never()).generateToken(any(GenerateTokenVo.class));
        ArgumentCaptor<AccountEngageMailVo> mailCaptor = ArgumentCaptor.forClass(AccountEngageMailVo.class);
        verify(mailService).sendResetPasswordMail(mailCaptor.capture());
        AccountEngageMailVo accountEngageMailVo = mailCaptor.getValue();
        assertThat(accountEngageMailVo.getEmail()).isEqualTo(EMAIL);
        assertThat(accountEngageMailVo.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(accountEngageMailVo.getToken()).isEqualTo(RESET_TOKEN);
    }

    @Test
    void should_generate_reset_token_when_there_is_no_live_token() throws Exception {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(buildAccountDto()));
        when(tokenService.retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.RESET_PASSWORD)).thenReturn(Optional.empty());
        when(tokenService.generateToken(any(GenerateTokenVo.class))).thenReturn(buildTokenDto());

        accountPasswordResetService.sendResetPasswordMail(buildInitializeResetPasswordVo());

        ArgumentCaptor<GenerateTokenVo> tokenCaptor = ArgumentCaptor.forClass(GenerateTokenVo.class);
        verify(tokenService).generateToken(tokenCaptor.capture());
        GenerateTokenVo generateTokenVo = tokenCaptor.getValue();
        assertThat(generateTokenVo.getRelatedObject()).isEqualTo(ACCOUNT_ID);
        assertThat(generateTokenVo.getTokenType()).isEqualTo(TokenType.RESET_PASSWORD);
        assertThat(generateTokenVo.getUniqueToken()).isNotBlank();
        assertThat(generateTokenVo.getCommonToken()).isNotBlank();
        assertThat(generateTokenVo.getTtl()).isEqualTo(RESET_PASSWORD_TTL);
        verify(mailService).sendResetPasswordMail(any(AccountEngageMailVo.class));
    }

    @Test
    void should_not_throw_exception_when_reset_mail_cannot_be_sent() throws Exception {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(buildAccountDto()));
        when(tokenService.retrieveValidTokenWithRelatedObject(ACCOUNT_ID, TokenType.RESET_PASSWORD)).thenReturn(Optional.of(buildTokenDto()));
        doThrow(new RuntimeException("smtp down")).when(mailService).sendResetPasswordMail(any(AccountEngageMailVo.class));

        assertThatCode(() -> accountPasswordResetService.sendResetPasswordMail(buildInitializeResetPasswordVo()))
                .doesNotThrowAnyException();
    }

    @Test
    void should_reset_password_to_random_one_that_needs_change_inside_lock_and_mail_it() throws Exception {
        TokenDto tokenDto = buildTokenDto();
        when(tokenService.retrieveValidToken(RESET_TOKEN, TokenType.RESET_PASSWORD)).thenReturn(tokenDto);
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto());

        String accountId = accountPasswordResetService.validateAndResetAccountPassword(RESET_TOKEN, LocaleType.TR);

        assertThat(accountId).isEqualTo(ACCOUNT_ID);
        ArgumentCaptor<AccountPasswordVo> passwordCaptor = ArgumentCaptor.forClass(AccountPasswordVo.class);
        ArgumentCaptor<AccountEngageMailVo> mailCaptor = ArgumentCaptor.forClass(AccountEngageMailVo.class);
        InOrder inOrder = Mockito.inOrder(tokenService, accountLockService, accountRetrieveService, accountPasswordService, accountUpdateService, mailService);
        inOrder.verify(tokenService).retrieveValidToken(RESET_TOKEN, TokenType.RESET_PASSWORD);
        inOrder.verify(accountLockService).lockAccountForPasswordReset(ACCOUNT_ID);
        inOrder.verify(tokenService).retrieveValidToken(RESET_TOKEN, TokenType.RESET_PASSWORD);
        inOrder.verify(accountRetrieveService).retrieve(ACCOUNT_ID);
        inOrder.verify(accountPasswordService).updateAccountPassword(passwordCaptor.capture());
        inOrder.verify(accountUpdateService).updateEmailConfirmed(ACCOUNT_ID, Boolean.TRUE);
        inOrder.verify(tokenService).passivizeToken(TOKEN_ID, ACCOUNT_ID, PassiveReason.USER_ACTION);
        inOrder.verify(mailService).sendNewPasswordMail(mailCaptor.capture());
        inOrder.verify(accountLockService).unlockAccountForPasswordReset(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
        AccountPasswordVo accountPasswordVo = passwordCaptor.getValue();
        AccountEngageMailVo accountEngageMailVo = mailCaptor.getValue();
        assertThat(accountPasswordVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountPasswordVo.getAutoGenerated()).isTrue();
        assertThat(accountPasswordVo.getChangeRequired()).isTrue();
        assertThat(accountPasswordVo.getClearText()).isNotBlank();
        assertThat(accountEngageMailVo.getEmail()).isEqualTo(EMAIL);
        assertThat(accountEngageMailVo.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(accountEngageMailVo.getToken()).isEqualTo(accountPasswordVo.getClearText());
    }

    @Test
    void should_unlock_account_when_token_is_used_by_another_request_inside_lock() {
        TokenDto tokenDto = buildTokenDto();
        when(tokenService.retrieveValidToken(RESET_TOKEN, TokenType.RESET_PASSWORD))
                .thenReturn(tokenDto)
                .thenThrow(new NotFoundException());

        assertThatThrownBy(() -> accountPasswordResetService.validateAndResetAccountPassword(RESET_TOKEN, LocaleType.EN))
                .isInstanceOf(NotFoundException.class);

        verify(accountLockService).unlockAccountForPasswordReset(ACCOUNT_ID);
        verifyNoInteractions(accountPasswordService, accountUpdateService, mailService);
    }

    @Test
    void should_not_reset_password_when_account_is_already_locked() {
        when(tokenService.retrieveValidToken(RESET_TOKEN, TokenType.RESET_PASSWORD)).thenReturn(buildTokenDto());
        doThrow(new LockedException(LockSourceType.ACCOUNT_PASSWORD_RESET, ACCOUNT_ID)).when(accountLockService).lockAccountForPasswordReset(ACCOUNT_ID);

        assertThatThrownBy(() -> accountPasswordResetService.validateAndResetAccountPassword(RESET_TOKEN, LocaleType.EN))
                .isInstanceOf(LockedException.class);

        verify(accountLockService, never()).unlockAccountForPasswordReset(anyString());
        verifyNoInteractions(accountPasswordService, accountUpdateService, mailService);
    }

    @Test
    void should_complete_reset_when_new_password_mail_cannot_be_sent() throws Exception {
        when(tokenService.retrieveValidToken(RESET_TOKEN, TokenType.RESET_PASSWORD)).thenReturn(buildTokenDto());
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto());
        doThrow(new RuntimeException("smtp down")).when(mailService).sendNewPasswordMail(any(AccountEngageMailVo.class));

        assertThatCode(() -> accountPasswordResetService.validateAndResetAccountPassword(RESET_TOKEN, LocaleType.EN))
                .doesNotThrowAnyException();

        verify(tokenService).passivizeToken(TOKEN_ID, ACCOUNT_ID, PassiveReason.USER_ACTION);
        verify(accountLockService).unlockAccountForPasswordReset(ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_reset_token_is_not_valid() {
        when(tokenService.retrieveValidToken(RESET_TOKEN, TokenType.RESET_PASSWORD)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> accountPasswordResetService.validateAndResetAccountPassword(RESET_TOKEN, LocaleType.EN))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(accountLockService, accountPasswordService, accountUpdateService, mailService);
    }

    private InitializeResetPasswordVo buildInitializeResetPasswordVo() {
        InitializeResetPasswordVo initializeResetPasswordVo = new InitializeResetPasswordVo();
        initializeResetPasswordVo.setEmail(EMAIL);
        initializeResetPasswordVo.setLocale(LocaleType.TR);
        return initializeResetPasswordVo;
    }

    private AccountDto buildAccountDto() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setEmail(EMAIL);
        return accountDto;
    }

    private TokenDto buildTokenDto() {
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(TOKEN_ID);
        tokenDto.setRelatedObject(ACCOUNT_ID);
        tokenDto.setUniqueToken(RESET_TOKEN);
        return tokenDto;
    }
}
