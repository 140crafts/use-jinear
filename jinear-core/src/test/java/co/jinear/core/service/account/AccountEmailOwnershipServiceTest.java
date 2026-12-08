package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountEmailOwnershipServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountPasswordService accountPasswordService;
    @Mock
    private AccountUpdateService accountUpdateService;

    private AccountEmailOwnershipService accountEmailOwnershipService;

    @BeforeEach
    void setUp() {
        accountEmailOwnershipService = new AccountEmailOwnershipService(
                accountRetrieveService,
                accountPasswordService,
                accountUpdateService
        );
    }

    @Test
    void should_replace_password_and_confirm_email_when_email_is_unconfirmed() {
        givenAccount(Boolean.FALSE);

        accountEmailOwnershipService.confirmEmailOwnership(ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(accountRetrieveService, accountPasswordService, accountUpdateService);
        inOrder.verify(accountRetrieveService).retrieve(ACCOUNT_ID);
        inOrder.verify(accountPasswordService).replaceWithRandomPassword(ACCOUNT_ID);
        inOrder.verify(accountUpdateService).updateEmailConfirmed(ACCOUNT_ID, Boolean.TRUE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_treat_missing_email_confirmed_value_as_unconfirmed() {
        givenAccount(null);

        accountEmailOwnershipService.confirmEmailOwnership(ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(accountPasswordService, accountUpdateService);
        inOrder.verify(accountPasswordService).replaceWithRandomPassword(ACCOUNT_ID);
        inOrder.verify(accountUpdateService).updateEmailConfirmed(ACCOUNT_ID, Boolean.TRUE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_keep_password_when_email_is_already_confirmed() {
        givenAccount(Boolean.TRUE);

        accountEmailOwnershipService.confirmEmailOwnership(ACCOUNT_ID);

        verifyNoInteractions(accountPasswordService, accountUpdateService);
    }

    private void givenAccount(Boolean emailConfirmed) {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setEmailConfirmed(emailConfirmed);
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(accountDto);
    }
}
