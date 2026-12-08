package co.jinear.core.service.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.model.vo.auth.AuthVo;
import co.jinear.core.service.account.AccountEmailOwnershipService;
import co.jinear.core.service.account.AccountInitializeService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.account.AccountRoleService;
import co.jinear.core.service.token.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SingleUseLoginTokenAuthenticationStrategyTest extends BaseTest {

    private static final String TOKEN_ID = "token-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String UNIQUE_TOKEN = "unique-token-1";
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

    private SingleUseLoginTokenAuthenticationStrategy singleUseLoginTokenAuthenticationStrategy;

    @BeforeEach
    void setUp() {
        singleUseLoginTokenAuthenticationStrategy = new SingleUseLoginTokenAuthenticationStrategy(
                tokenService,
                accountRetrieveService,
                accountInitializeService,
                accountEmailOwnershipService,
                accountRoleService
        );
    }

    @Test
    void should_be_single_use_login_token_strategy() {
        assertThat(singleUseLoginTokenAuthenticationStrategy.getType()).isEqualTo(ProviderType.SINGLE_USE_LOGIN_TOKEN);
    }

    @Test
    void should_use_token_then_confirm_email_ownership_of_related_account() {
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(TOKEN_ID);
        tokenDto.setRelatedObject(ACCOUNT_ID);
        tokenDto.setUniqueToken(UNIQUE_TOKEN);
        when(tokenService.retrieveValidToken(UNIQUE_TOKEN, TokenType.SINGLE_USE_LOGIN_TOKEN)).thenReturn(tokenDto);
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(AUTHORITIES);

        AuthResponseVo authResponseVo = singleUseLoginTokenAuthenticationStrategy.auth(buildAuthVo());

        assertThat(authResponseVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(authResponseVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(authResponseVo.getAuthorities()).isSameAs(AUTHORITIES);
        InOrder inOrder = Mockito.inOrder(tokenService, accountEmailOwnershipService, accountRoleService);
        inOrder.verify(tokenService).retrieveValidToken(UNIQUE_TOKEN, TokenType.SINGLE_USE_LOGIN_TOKEN);
        inOrder.verify(tokenService).passivizeToken(TOKEN_ID, ACCOUNT_ID, PassiveReason.SINGLE_LOGIN_TOKEN_USED);
        inOrder.verify(accountEmailOwnershipService).confirmEmailOwnership(ACCOUNT_ID);
        inOrder.verify(accountRoleService).retrieveAccountAuthorities(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(accountRetrieveService, accountInitializeService);
    }

    @Test
    void should_throw_not_found_when_token_is_not_valid() {
        when(tokenService.retrieveValidToken(UNIQUE_TOKEN, TokenType.SINGLE_USE_LOGIN_TOKEN)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> singleUseLoginTokenAuthenticationStrategy.auth(buildAuthVo()))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(accountEmailOwnershipService, accountRoleService);
    }

    private AuthVo buildAuthVo() {
        AuthVo authVo = new AuthVo();
        authVo.setCode(UNIQUE_TOKEN);
        authVo.setLocale(LocaleType.TR);
        return authVo;
    }
}
