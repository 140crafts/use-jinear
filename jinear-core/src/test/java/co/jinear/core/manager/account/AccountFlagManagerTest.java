package co.jinear.core.manager.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.account.AccountTourState;
import co.jinear.core.model.request.account.AccountTourStateUpdateRequest;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountFlagService;
import co.jinear.core.validator.account.AccountTourStateValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountFlagManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AccountTourStateValidator accountTourStateValidator;
    @Mock
    private AccountFlagService accountFlagService;

    private AccountFlagManager accountFlagManager;

    @BeforeEach
    void setUp() {
        accountFlagManager = new AccountFlagManager(
                sessionInfoService,
                accountTourStateValidator,
                accountFlagService
        );
    }

    @Test
    void should_set_the_tour_state_of_the_current_account_after_validation() {
        AccountTourStateUpdateRequest request = buildRequest(AccountTourState.COMPLETED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        accountFlagManager.updateTourState(request);

        InOrder inOrder = Mockito.inOrder(accountTourStateValidator, accountFlagService);
        inOrder.verify(accountTourStateValidator).validateAccountCanSet(AccountTourState.COMPLETED);
        inOrder.verify(accountFlagService).setTourState(ACCOUNT_ID, AccountTourState.COMPLETED);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_set_the_tour_state_when_validation_fails() {
        AccountTourStateUpdateRequest request = buildRequest(AccountTourState.WAITING);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(accountTourStateValidator).validateAccountCanSet(AccountTourState.WAITING);

        assertThatThrownBy(() -> accountFlagManager.updateTourState(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountFlagService);
    }

    private AccountTourStateUpdateRequest buildRequest(AccountTourState tourState) {
        AccountTourStateUpdateRequest request = new AccountTourStateUpdateRequest();
        request.setTourState(tourState);
        return request;
    }
}
