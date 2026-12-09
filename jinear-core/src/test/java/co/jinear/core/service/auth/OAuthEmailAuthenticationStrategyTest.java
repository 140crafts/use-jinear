package co.jinear.core.service.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.model.vo.auth.AuthVo;
import co.jinear.core.service.account.AccountEmailOwnershipService;
import co.jinear.core.service.account.AccountInitializeService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.account.AccountRoleService;
import co.jinear.core.validator.account.AccountRegistrationValidator;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OAuthEmailAuthenticationStrategyTest extends BaseTest {

    private static final String EMAIL = "user@example.com";
    private static final String ACCOUNT_ID = "account-1";
    private static final String NEW_ACCOUNT_ID = "account-new";
    private static final Collection<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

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

    private OAuthEmailAuthenticationStrategy oAuthEmailAuthenticationStrategy;

    @BeforeEach
    void setUp() {
        oAuthEmailAuthenticationStrategy = new OAuthEmailAuthenticationStrategy(
                accountRetrieveService,
                accountInitializeService,
                accountEmailOwnershipService,
                accountRoleService,
                accountRegistrationValidator
        );
    }

    @Test
    void should_be_oauth_mail_strategy() {
        assertThat(oAuthEmailAuthenticationStrategy.getType()).isEqualTo(ProviderType.OAUTH_MAIL);
    }

    @Test
    void should_authenticate_existing_account_and_confirm_email_ownership() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(accountDto));
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(AUTHORITIES);

        AuthResponseVo authResponseVo = oAuthEmailAuthenticationStrategy.auth(buildAuthVo(EMAIL));

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(authResponseVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(authResponseVo.getAuthorities()).isSameAs(AUTHORITIES);
        InOrder inOrder = Mockito.inOrder(accountRetrieveService, accountEmailOwnershipService, accountRoleService);
        inOrder.verify(accountRetrieveService).retrieveByEmailOptional(EMAIL);
        inOrder.verify(accountEmailOwnershipService).confirmEmailOwnership(ACCOUNT_ID);
        inOrder.verify(accountRoleService).retrieveAccountAuthorities(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(accountInitializeService);
    }

    @Test
    void should_create_confirmed_account_when_email_has_no_account() {
        AccountDto newAccount = new AccountDto();
        newAccount.setAccountId(NEW_ACCOUNT_ID);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(accountInitializeService.initializeAccount(any(AccountInitializeVo.class))).thenReturn(newAccount);

        AuthResponseVo authResponseVo = oAuthEmailAuthenticationStrategy.auth(buildAuthVo(EMAIL));

        assertThat(authResponseVo.getAccountId()).isEqualTo(NEW_ACCOUNT_ID);
        ArgumentCaptor<AccountInitializeVo> initializeCaptor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        verify(accountInitializeService).initializeAccount(initializeCaptor.capture());
        assertThat(initializeCaptor.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(initializeCaptor.getValue().getEmailConfirmed()).isTrue();
        verify(accountEmailOwnershipService).confirmEmailOwnership(NEW_ACCOUNT_ID);
    }

    @Test
    void should_refuse_new_account_when_registration_is_closed() {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        doThrow(new BusinessException("account.registration-closed")).when(accountRegistrationValidator).validateRegistrationIsOpen();

        assertThatThrownBy(() -> oAuthEmailAuthenticationStrategy.auth(buildAuthVo(EMAIL)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.registration-closed");

        verifyNoInteractions(accountInitializeService, accountEmailOwnershipService, accountRoleService);
    }

    @Test
    void should_throw_exception_when_email_is_missing() {
        assertThatThrownBy(() -> oAuthEmailAuthenticationStrategy.auth(buildAuthVo(null)))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountRetrieveService, accountInitializeService, accountEmailOwnershipService, accountRoleService);
    }

    private AuthVo buildAuthVo(String email) {
        AuthVo authVo = new AuthVo();
        authVo.setEmail(email);
        authVo.setLocale(LocaleType.TR);
        return authVo;
    }
}
