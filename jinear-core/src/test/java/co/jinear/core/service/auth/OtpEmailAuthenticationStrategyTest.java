package co.jinear.core.service.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.model.vo.auth.AuthVo;
import co.jinear.core.service.account.AccountEmailOwnershipService;
import co.jinear.core.service.account.AccountInitializeService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.account.AccountRoleService;
import co.jinear.core.service.token.TokenService;
import co.jinear.core.validator.account.AccountRegistrationValidator;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OtpEmailAuthenticationStrategyTest extends BaseTest {

    private static final String CSRF = "csrf-1";
    private static final String TOKEN_ID = "token-1";
    private static final String EMAIL = "user@example.com";
    private static final String ACCOUNT_ID = "account-1";
    private static final String NEW_ACCOUNT_ID = "account-new";
    private static final String REAL_CODE = "123456";
    private static final String WRONG_CODE = "000000";
    private static final Collection<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

    @Mock
    private TokenService tokenService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountInitializeService accountInitializeService;
    @Mock
    private AccountEmailOwnershipService accountEmailOwnershipService;
    @Mock
    private AccountRoleService accountRoleService;
    @Mock
    private AccountRegistrationValidator accountRegistrationValidator;

    private OtpEmailAuthenticationStrategy otpEmailAuthenticationStrategy;

    @BeforeEach
    void setUp() {
        otpEmailAuthenticationStrategy = new OtpEmailAuthenticationStrategy(
                tokenService,
                accountRetrieveService,
                accountInitializeService,
                accountEmailOwnershipService,
                accountRoleService,
                accountRegistrationValidator
        );
    }

    @Test
    void should_be_otp_mail_strategy() {
        assertThat(otpEmailAuthenticationStrategy.getType()).isEqualTo(ProviderType.OTP_MAIL);
    }

    @Test
    void should_charge_and_reject_wrong_code() {
        givenValidToken();

        assertThatThrownBy(() -> otpEmailAuthenticationStrategy.auth(buildAuthVo(WRONG_CODE)))
                .isInstanceOf(NoAccessException.class);

        verify(tokenService).chargeAttempt(TOKEN_ID);
        verify(tokenService, never()).passivizeToken(anyString(), anyString(), any(PassiveReason.class));
        verifyNoInteractions(accountRetrieveService, accountInitializeService, accountEmailOwnershipService, accountRoleService);
    }

    @Test
    void should_reject_attempt_over_limit_before_code_is_checked() {
        givenValidToken();
        doThrow(new NoAccessException()).when(tokenService).chargeAttempt(TOKEN_ID);

        assertThatThrownBy(() -> otpEmailAuthenticationStrategy.auth(buildAuthVo(REAL_CODE)))
                .isInstanceOf(NoAccessException.class);

        verify(tokenService, never()).passivizeToken(anyString(), anyString(), any(PassiveReason.class));
        verifyNoInteractions(accountRetrieveService);
    }

    @Test
    void should_charge_correct_code_then_use_token_and_confirm_email_ownership() {
        givenValidToken();
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(AUTHORITIES);

        AuthResponseVo authResponseVo = otpEmailAuthenticationStrategy.auth(buildAuthVo(REAL_CODE));

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(authResponseVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(authResponseVo.getAuthorities()).isSameAs(AUTHORITIES);
        InOrder inOrder = Mockito.inOrder(tokenService, accountRetrieveService, accountEmailOwnershipService, accountRoleService);
        inOrder.verify(tokenService).retrieveValidToken(CSRF, TokenType.EMAIL_LOGIN);
        inOrder.verify(tokenService).chargeAttempt(TOKEN_ID);
        inOrder.verify(accountRetrieveService).retrieveByEmailOptional(EMAIL);
        inOrder.verify(tokenService).passivizeToken(TOKEN_ID, ACCOUNT_ID, PassiveReason.EMAIL_LOGIN_TOKEN_USED);
        inOrder.verify(accountEmailOwnershipService).confirmEmailOwnership(ACCOUNT_ID);
        inOrder.verify(accountRoleService).retrieveAccountAuthorities(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(accountInitializeService);
    }

    @Test
    void should_create_confirmed_account_when_email_has_no_account() {
        givenValidToken();
        AccountDto newAccount = new AccountDto();
        newAccount.setAccountId(NEW_ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(accountInitializeService.initializeAccount(any(AccountInitializeVo.class))).thenReturn(newAccount);

        AuthResponseVo authResponseVo = otpEmailAuthenticationStrategy.auth(buildAuthVo(REAL_CODE));

        assertThat(authResponseVo.getAccountId()).isEqualTo(NEW_ACCOUNT_ID);
        ArgumentCaptor<AccountInitializeVo> initializeCaptor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        verify(accountInitializeService).initializeAccount(initializeCaptor.capture());
        assertThat(initializeCaptor.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(initializeCaptor.getValue().getEmailConfirmed()).isTrue();
        assertThat(initializeCaptor.getValue().getPassword()).isNull();
        verify(tokenService).passivizeToken(TOKEN_ID, NEW_ACCOUNT_ID, PassiveReason.EMAIL_LOGIN_TOKEN_USED);
    }

    @Test
    void should_refuse_new_account_and_keep_token_when_registration_is_closed() {
        givenValidToken();
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        doThrow(new BusinessException("account.registration-closed")).when(accountRegistrationValidator).validateRegistrationIsOpen();

        assertThatThrownBy(() -> otpEmailAuthenticationStrategy.auth(buildAuthVo(REAL_CODE)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.registration-closed");

        verifyNoInteractions(accountInitializeService, accountEmailOwnershipService, accountRoleService);
        verify(tokenService, never()).passivizeToken(anyString(), anyString(), any(PassiveReason.class));
    }

    @Test
    void should_log_in_existing_account_without_registration_check() {
        givenValidToken();
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));

        AuthResponseVo authResponseVo = otpEmailAuthenticationStrategy.auth(buildAuthVo(REAL_CODE));

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        verifyNoInteractions(accountRegistrationValidator, accountInitializeService);
    }

    @Test
    void should_throw_not_found_when_csrf_has_no_valid_token() {
        when(tokenService.retrieveValidToken(CSRF, TokenType.EMAIL_LOGIN)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> otpEmailAuthenticationStrategy.auth(buildAuthVo(REAL_CODE)))
                .isInstanceOf(NotFoundException.class);

        verify(tokenService, never()).chargeAttempt(anyString());
        verifyNoInteractions(accountRetrieveService);
    }

    private void givenValidToken() {
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(TOKEN_ID);
        tokenDto.setRelatedObject(EMAIL);
        tokenDto.setCommonToken(REAL_CODE);
        when(tokenService.retrieveValidToken(CSRF, TokenType.EMAIL_LOGIN)).thenReturn(tokenDto);
    }

    private AuthVo buildAuthVo(String code) {
        AuthVo authVo = new AuthVo();
        authVo.setCsrf(CSRF);
        authVo.setCode(code);
        authVo.setLocale(LocaleType.TR);
        return authVo;
    }
}
