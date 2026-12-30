package co.jinear.core.service.account;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.config.properties.MailProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.enumtype.account.AccountType;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.service.token.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountEmailUpdateServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String ADMIN_ACCOUNT_ID = "admin-account-1";
    private static final String EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES = " New@Jinear.TEST ";
    private static final String NORMALIZED_EMAIL = "new@jinear.test";
    private static final String CURRENT_EMAIL = "current@jinear.test";
    private static final String CONFIGURED_ADMIN_EMAIL = "admin@jinear.test";
    private static final String CONFIGURED_ADMIN_EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES = " Admin@Jinear.TEST ";
    private static final String CONFIRM_EMAIL_TOKEN_ID = "confirm-email-token-1";
    private static final String RESET_PASSWORD_TOKEN_ID = "reset-password-token-1";

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountUpdateService accountUpdateService;
    @Mock
    private TokenService tokenService;

    private MailProperties mailProperties;
    private GenericJinearProperties genericJinearProperties;
    private AccountEmailUpdateService accountEmailUpdateService;

    @BeforeEach
    void setUp() {
        mailProperties = new MailProperties();
        mailProperties.setMailHost("smtp.real-host.com");
        genericJinearProperties = new GenericJinearProperties();
        genericJinearProperties.setManagementEnabled(Boolean.TRUE);
        genericJinearProperties.setAdminEmail(CONFIGURED_ADMIN_EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES);
        accountEmailUpdateService = new AccountEmailUpdateService(
                accountRetrieveService,
                accountUpdateService,
                tokenService,
                mailProperties,
                genericJinearProperties
        );
    }

    @Test
    void should_store_normalized_email_as_unconfirmed_when_mail_is_configured_and_passivize_tokens_sent_to_previous_email() {
        givenAccount(ACCOUNT_ID, Boolean.FALSE);
        when(accountRetrieveService.retrieveByEmailOptional(NORMALIZED_EMAIL)).thenReturn(Optional.empty());
        givenValidToken(TokenType.CONFIRM_EMAIL, CONFIRM_EMAIL_TOKEN_ID);
        givenValidToken(TokenType.RESET_PASSWORD, RESET_PASSWORD_TOKEN_ID);

        accountEmailUpdateService.updateEmail(ACCOUNT_ID, EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES, ADMIN_ACCOUNT_ID);

        verify(accountUpdateService).updateEmailAndEmailConfirmed(ACCOUNT_ID, NORMALIZED_EMAIL, false);
        verify(tokenService).passivizeToken(CONFIRM_EMAIL_TOKEN_ID, ADMIN_ACCOUNT_ID, PassiveReason.USER_ACTION);
        verify(tokenService).passivizeToken(RESET_PASSWORD_TOKEN_ID, ADMIN_ACCOUNT_ID, PassiveReason.USER_ACTION);
    }

    @Test
    void should_store_email_as_confirmed_when_mail_is_not_configured() {
        mailProperties.setMailHost("");
        givenAccount(ACCOUNT_ID, Boolean.FALSE);
        when(accountRetrieveService.retrieveByEmailOptional(NORMALIZED_EMAIL)).thenReturn(Optional.empty());
        when(tokenService.retrieveValidTokenWithRelatedObject(anyString(), any(TokenType.class))).thenReturn(Optional.empty());

        accountEmailUpdateService.updateEmail(ACCOUNT_ID, EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES, ADMIN_ACCOUNT_ID);

        verify(accountUpdateService).updateEmailAndEmailConfirmed(ACCOUNT_ID, NORMALIZED_EMAIL, true);
    }

    @Test
    void should_store_email_without_token_passivation_when_no_token_was_sent_to_previous_email() {
        givenAccount(ACCOUNT_ID, Boolean.FALSE);
        when(accountRetrieveService.retrieveByEmailOptional(NORMALIZED_EMAIL)).thenReturn(Optional.empty());
        when(tokenService.retrieveValidTokenWithRelatedObject(anyString(), any(TokenType.class))).thenReturn(Optional.empty());

        accountEmailUpdateService.updateEmail(ACCOUNT_ID, NORMALIZED_EMAIL, ADMIN_ACCOUNT_ID);

        verify(accountUpdateService).updateEmailAndEmailConfirmed(ACCOUNT_ID, NORMALIZED_EMAIL, false);
        verify(tokenService, never()).passivizeToken(anyString(), anyString(), any(PassiveReason.class));
    }

    @Test
    void should_store_email_that_the_same_account_already_has_in_other_letter_case() {
        givenAccount(ACCOUNT_ID, Boolean.FALSE);
        AccountDto sameAccount = buildAccount(ACCOUNT_ID, Boolean.FALSE);
        when(accountRetrieveService.retrieveByEmailOptional(NORMALIZED_EMAIL)).thenReturn(Optional.of(sameAccount));
        when(tokenService.retrieveValidTokenWithRelatedObject(anyString(), any(TokenType.class))).thenReturn(Optional.empty());

        accountEmailUpdateService.updateEmail(ACCOUNT_ID, EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES, ADMIN_ACCOUNT_ID);

        verify(accountUpdateService).updateEmailAndEmailConfirmed(ACCOUNT_ID, NORMALIZED_EMAIL, false);
    }

    @Test
    void should_refuse_email_that_another_account_uses() {
        givenAccount(ACCOUNT_ID, Boolean.FALSE);
        AccountDto otherAccount = buildAccount(OTHER_ACCOUNT_ID, Boolean.FALSE);
        when(accountRetrieveService.retrieveByEmailOptional(NORMALIZED_EMAIL)).thenReturn(Optional.of(otherAccount));

        assertThatThrownBy(() -> accountEmailUpdateService.updateEmail(ACCOUNT_ID, EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES, ADMIN_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.email-in-use-by-another-account");

        verifyNoInteractions(accountUpdateService, tokenService);
    }

    @Test
    void should_refuse_deleted_account() {
        givenAccount(ACCOUNT_ID, Boolean.TRUE);

        assertThatThrownBy(() -> accountEmailUpdateService.updateEmail(ACCOUNT_ID, NORMALIZED_EMAIL, ADMIN_ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verify(accountRetrieveService, never()).retrieveByEmailOptional(anyString());
        verifyNoInteractions(accountUpdateService, tokenService);
    }

    @Test
    void should_refuse_email_for_an_agent_account() {
        AccountDto agentAccountDto = buildAccount(ACCOUNT_ID, Boolean.FALSE);
        agentAccountDto.setEmail(null);
        agentAccountDto.setAccountType(AccountType.AGENT);
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(agentAccountDto);

        assertThatThrownBy(() -> accountEmailUpdateService.updateEmail(ACCOUNT_ID, NORMALIZED_EMAIL, ADMIN_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.agent-email-change-not-allowed");

        verify(accountRetrieveService, never()).retrieveByEmailOptional(anyString());
        verifyNoInteractions(accountUpdateService, tokenService);
    }

    @Test
    void should_refuse_email_change_of_configured_admin_account() {
        givenAccountWithEmail(ACCOUNT_ID, CONFIGURED_ADMIN_EMAIL);

        assertThatThrownBy(() -> accountEmailUpdateService.updateEmail(ACCOUNT_ID, NORMALIZED_EMAIL, ADMIN_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.configured-admin-email-change-not-allowed");

        verify(accountRetrieveService, never()).retrieveByEmailOptional(anyString());
        verifyNoInteractions(accountUpdateService, tokenService);
    }

    @Test
    void should_store_email_of_account_with_configured_admin_email_when_management_is_disabled() {
        genericJinearProperties.setManagementEnabled(Boolean.FALSE);
        givenAccountWithEmail(ACCOUNT_ID, CONFIGURED_ADMIN_EMAIL);
        when(accountRetrieveService.retrieveByEmailOptional(NORMALIZED_EMAIL)).thenReturn(Optional.empty());
        when(tokenService.retrieveValidTokenWithRelatedObject(anyString(), any(TokenType.class))).thenReturn(Optional.empty());

        accountEmailUpdateService.updateEmail(ACCOUNT_ID, NORMALIZED_EMAIL, ADMIN_ACCOUNT_ID);

        verify(accountUpdateService).updateEmailAndEmailConfirmed(ACCOUNT_ID, NORMALIZED_EMAIL, false);
    }

    private void givenAccountWithEmail(String accountId, String email) {
        AccountDto accountDto = buildAccount(accountId, Boolean.FALSE);
        accountDto.setEmail(email);
        when(accountRetrieveService.retrieve(accountId)).thenReturn(accountDto);
    }

    private void givenAccount(String accountId, Boolean ghost) {
        AccountDto accountDto = buildAccount(accountId, ghost);
        when(accountRetrieveService.retrieve(accountId)).thenReturn(accountDto);
    }

    private void givenValidToken(TokenType tokenType, String tokenId) {
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(tokenId);
        when(tokenService.retrieveValidTokenWithRelatedObject(ACCOUNT_ID, tokenType)).thenReturn(Optional.of(tokenDto));
    }

    private AccountDto buildAccount(String accountId, Boolean ghost) {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(accountId);
        accountDto.setEmail(CURRENT_EMAIL);
        accountDto.setGhost(ghost);
        return accountDto;
    }
}
