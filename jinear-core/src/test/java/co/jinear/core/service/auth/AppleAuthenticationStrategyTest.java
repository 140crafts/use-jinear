package co.jinear.core.service.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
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
import co.jinear.core.service.auth.apple.AppleUserOperationService;
import co.jinear.core.service.client.apple.SignInWithAppleCallerService;
import co.jinear.core.service.client.apple.model.IdTokenPayload;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AppleAuthenticationStrategyTest extends BaseTest {

    private static final String AUTHORIZATION_CODE = "apple-code";
    private static final String APPLE_EMAIL = "user@privaterelay.appleid.com";
    private static final String APPLE_SUB = "apple-sub-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String NEW_ACCOUNT_ID = "account-new";
    private static final Collection<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

    @Mock
    private AppleUserOperationService appleUserOperationService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private SignInWithAppleCallerService signInWithAppleCallerService;
    @Mock
    private AccountInitializeService accountInitializeService;
    @Mock
    private AccountEmailOwnershipService accountEmailOwnershipService;
    @Mock
    private AccountRoleService accountRoleService;
    @Mock
    private AccountRegistrationValidator accountRegistrationValidator;

    private AppleAuthenticationStrategy appleAuthenticationStrategy;

    @BeforeEach
    void setUp() {
        appleAuthenticationStrategy = new AppleAuthenticationStrategy(
                appleUserOperationService,
                accountRetrieveService,
                signInWithAppleCallerService,
                accountInitializeService,
                accountEmailOwnershipService,
                accountRoleService,
                accountRegistrationValidator
        );
    }

    @Test
    void should_be_sign_in_with_apple_strategy() {
        assertThat(appleAuthenticationStrategy.getType()).isEqualTo(ProviderType.SIGN_IN_WITH_APPLE);
    }

    @Test
    void should_authenticate_account_with_apple_email_and_confirm_email_ownership() {
        IdTokenPayload idTokenPayload = buildIdTokenPayload();
        AccountDto accountDto = buildAccountDto(ACCOUNT_ID);
        when(signInWithAppleCallerService.appleAuth(AUTHORIZATION_CODE, true)).thenReturn(idTokenPayload);
        when(accountRetrieveService.retrieveByEmailOptional(APPLE_EMAIL)).thenReturn(Optional.of(accountDto));
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(AUTHORITIES);

        AuthResponseVo authResponseVo = appleAuthenticationStrategy.auth(buildAuthVo(Boolean.TRUE));

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(authResponseVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(authResponseVo.getAuthorities()).isSameAs(AUTHORITIES);
        InOrder inOrder = Mockito.inOrder(signInWithAppleCallerService, accountRetrieveService, accountEmailOwnershipService, accountRoleService);
        inOrder.verify(signInWithAppleCallerService).appleAuth(AUTHORIZATION_CODE, true);
        inOrder.verify(accountRetrieveService).retrieveByEmailOptional(APPLE_EMAIL);
        inOrder.verify(accountEmailOwnershipService).confirmEmailOwnership(ACCOUNT_ID);
        inOrder.verify(accountRoleService).retrieveAccountAuthorities(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(appleUserOperationService, accountInitializeService);
    }

    @Test
    void should_authenticate_account_linked_to_apple_user_when_email_has_no_account() {
        IdTokenPayload idTokenPayload = buildIdTokenPayload();
        AccountDto accountDto = buildAccountDto(ACCOUNT_ID);
        when(signInWithAppleCallerService.appleAuth(AUTHORIZATION_CODE, false)).thenReturn(idTokenPayload);
        when(accountRetrieveService.retrieveByEmailOptional(APPLE_EMAIL)).thenReturn(Optional.empty());
        when(appleUserOperationService.retrieveAccountIdWithAppleUserId(APPLE_SUB)).thenReturn(Optional.of(ACCOUNT_ID));
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(accountDto);

        AuthResponseVo authResponseVo = appleAuthenticationStrategy.auth(buildAuthVo(Boolean.FALSE));

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        verifyNoInteractions(accountEmailOwnershipService, accountInitializeService);
    }

    @Test
    void should_register_confirmed_account_without_password_and_link_apple_user_when_nothing_matches() {
        IdTokenPayload idTokenPayload = buildIdTokenPayload();
        AccountDto newAccount = buildAccountDto(NEW_ACCOUNT_ID);
        when(signInWithAppleCallerService.appleAuth(AUTHORIZATION_CODE, false)).thenReturn(idTokenPayload);
        when(accountRetrieveService.retrieveByEmailOptional(APPLE_EMAIL)).thenReturn(Optional.empty());
        when(appleUserOperationService.retrieveAccountIdWithAppleUserId(APPLE_SUB)).thenReturn(Optional.empty());
        when(accountInitializeService.initializeAccount(any(AccountInitializeVo.class))).thenReturn(newAccount);

        AuthResponseVo authResponseVo = appleAuthenticationStrategy.auth(buildAuthVo(Boolean.FALSE));

        assertThat(authResponseVo.getAccountId()).isEqualTo(NEW_ACCOUNT_ID);
        ArgumentCaptor<AccountInitializeVo> initializeCaptor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        InOrder inOrder = Mockito.inOrder(accountInitializeService, appleUserOperationService);
        inOrder.verify(accountInitializeService).initializeAccount(initializeCaptor.capture());
        inOrder.verify(appleUserOperationService).initialize(idTokenPayload, NEW_ACCOUNT_ID);
        AccountInitializeVo accountInitializeVo = initializeCaptor.getValue();
        assertThat(accountInitializeVo.getEmail()).isEqualTo(APPLE_EMAIL);
        assertThat(accountInitializeVo.getEmailConfirmed()).isTrue();
        assertThat(accountInitializeVo.getPassword()).isNull();
        assertThat(accountInitializeVo.getPasswordChangeRequired()).isFalse();
        assertThat(accountInitializeVo.getLocale()).isEqualTo(LocaleType.TR);
    }

    @Test
    void should_refuse_new_account_and_not_link_apple_user_when_registration_is_closed() {
        IdTokenPayload idTokenPayload = buildIdTokenPayload();
        when(signInWithAppleCallerService.appleAuth(AUTHORIZATION_CODE, false)).thenReturn(idTokenPayload);
        when(accountRetrieveService.retrieveByEmailOptional(APPLE_EMAIL)).thenReturn(Optional.empty());
        when(appleUserOperationService.retrieveAccountIdWithAppleUserId(APPLE_SUB)).thenReturn(Optional.empty());
        doThrow(new BusinessException("account.registration-closed")).when(accountRegistrationValidator).validateRegistrationIsOpen();

        assertThatThrownBy(() -> appleAuthenticationStrategy.auth(buildAuthVo(Boolean.FALSE)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.registration-closed");

        verifyNoInteractions(accountInitializeService, accountEmailOwnershipService, accountRoleService);
        verify(appleUserOperationService, never()).initialize(any(IdTokenPayload.class), anyString());
    }

    @Test
    void should_not_touch_accounts_when_apple_rejects_code() {
        when(signInWithAppleCallerService.appleAuth(AUTHORIZATION_CODE, false)).thenThrow(new BusinessException());

        assertThatThrownBy(() -> appleAuthenticationStrategy.auth(buildAuthVo(Boolean.FALSE)))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountRetrieveService, appleUserOperationService, accountInitializeService, accountEmailOwnershipService, accountRoleService);
    }

    @Test
    void should_not_log_in_to_existing_account_when_apple_email_is_not_verified() {
        IdTokenPayload idTokenPayload = buildIdTokenPayload();
        idTokenPayload.setEmailVerified(Boolean.FALSE);
        AccountDto accountDto = buildAccountDto(ACCOUNT_ID);
        AuthVo authVo = buildAuthVo(Boolean.TRUE);
        when(signInWithAppleCallerService.appleAuth(AUTHORIZATION_CODE, true)).thenReturn(idTokenPayload);
        Mockito.lenient().when(accountRetrieveService.retrieveByEmailOptional(APPLE_EMAIL)).thenReturn(Optional.of(accountDto));

        assertThatThrownBy(() -> appleAuthenticationStrategy.auth(authVo))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(accountEmailOwnershipService, accountRoleService, accountInitializeService, appleUserOperationService);
    }

    @Test
    void should_not_log_in_or_register_when_apple_token_has_no_email_verified_claim() {
        IdTokenPayload idTokenPayload = buildIdTokenPayload();
        idTokenPayload.setEmailVerified(null);
        AuthVo authVo = buildAuthVo(Boolean.FALSE);
        when(signInWithAppleCallerService.appleAuth(AUTHORIZATION_CODE, false)).thenReturn(idTokenPayload);

        assertThatThrownBy(() -> appleAuthenticationStrategy.auth(authVo))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(accountRetrieveService, accountEmailOwnershipService, accountRoleService, accountInitializeService, appleUserOperationService);
    }

    private IdTokenPayload buildIdTokenPayload() {
        IdTokenPayload idTokenPayload = new IdTokenPayload();
        idTokenPayload.setEmail(APPLE_EMAIL);
        idTokenPayload.setSub(APPLE_SUB);
        idTokenPayload.setEmailVerified(Boolean.TRUE);
        return idTokenPayload;
    }

    private AccountDto buildAccountDto(String accountId) {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(accountId);
        accountDto.setEmail(APPLE_EMAIL);
        return accountDto;
    }

    private AuthVo buildAuthVo(Boolean webClient) {
        AuthVo authVo = new AuthVo();
        authVo.setCode(AUTHORIZATION_CODE);
        authVo.setLocale(LocaleType.TR);
        authVo.setWebClient(webClient);
        return authVo;
    }
}
