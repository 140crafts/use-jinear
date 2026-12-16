package co.jinear.core.service.auth;

import co.jinear.core.config.properties.MailProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.auth.BadCredentialsException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.model.vo.auth.AuthVo;
import co.jinear.core.service.account.AccountPasswordService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.account.AccountRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmailPasswordAuthenticationStrategyTest extends BaseTest {

    private static final String EMAIL = "user@example.com";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSWORD = "password-1";
    private static final String CONFIGURED_MAIL_HOST = "smtp.real-host.com";
    private static final Collection<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountPasswordService accountPasswordService;
    @Mock
    private AccountRoleService accountRoleService;

    private MailProperties mailProperties;
    private EmailPasswordAuthenticationStrategy emailPasswordAuthenticationStrategy;

    @BeforeEach
    void setUp() {
        mailProperties = new MailProperties();
        mailProperties.setMailHost(CONFIGURED_MAIL_HOST);
        emailPasswordAuthenticationStrategy = new EmailPasswordAuthenticationStrategy(
                accountRetrieveService,
                accountPasswordService,
                accountRoleService,
                mailProperties
        );
    }

    @Test
    void should_be_password_mail_strategy() {
        assertThat(emailPasswordAuthenticationStrategy.getType()).isEqualTo(ProviderType.PASSWORD_MAIL);
    }

    @Test
    void should_reject_unconfirmed_email_after_correct_password() {
        givenAccount(Boolean.FALSE);

        assertThatThrownBy(() -> emailPasswordAuthenticationStrategy.auth(buildAuthVo()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.email-not-confirmed");

        verifyNoInteractions(accountRoleService);
    }

    @Test
    void should_treat_missing_email_confirmed_value_as_unconfirmed() {
        givenAccount(null);

        assertThatThrownBy(() -> emailPasswordAuthenticationStrategy.auth(buildAuthVo()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.email-not-confirmed");

        verifyNoInteractions(accountRoleService);
    }

    @Test
    void should_log_in_unconfirmed_email_when_mail_is_not_configured() {
        mailProperties.setMailHost("");
        givenAccount(Boolean.FALSE);
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(AUTHORITIES);

        AuthResponseVo authResponseVo = emailPasswordAuthenticationStrategy.auth(buildAuthVo());

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_reject_wrong_password_before_confirmation_is_checked() {
        givenAccount(Boolean.FALSE);
        doThrow(new BadCredentialsException()).when(accountPasswordService).validatePassword(ACCOUNT_ID, PASSWORD);

        assertThatThrownBy(() -> emailPasswordAuthenticationStrategy.auth(buildAuthVo()))
                .isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(accountRoleService);
    }

    @Test
    void should_log_in_confirmed_email_with_authorities_and_locale() {
        givenAccount(Boolean.TRUE);
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(AUTHORITIES);

        AuthResponseVo authResponseVo = emailPasswordAuthenticationStrategy.auth(buildAuthVo());

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(authResponseVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(authResponseVo.getAuthorities()).isSameAs(AUTHORITIES);
        InOrder inOrder = Mockito.inOrder(accountRetrieveService, accountPasswordService, accountRoleService);
        inOrder.verify(accountRetrieveService).retrieveByEmailOptional(EMAIL);
        inOrder.verify(accountPasswordService).validatePassword(ACCOUNT_ID, PASSWORD);
        inOrder.verify(accountRoleService).retrieveAccountAuthorities(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    private void givenAccount(Boolean emailConfirmed) {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setEmail(EMAIL);
        accountDto.setEmailConfirmed(emailConfirmed);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));
    }

    private AuthVo buildAuthVo() {
        AuthVo authVo = new AuthVo();
        authVo.setEmail(EMAIL);
        authVo.setCode(PASSWORD);
        authVo.setLocale(LocaleType.TR);
        return authVo;
    }
}
