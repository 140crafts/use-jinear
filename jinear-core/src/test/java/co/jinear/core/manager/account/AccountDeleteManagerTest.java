package co.jinear.core.manager.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.account.AccountDeleteEligibilityDto;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountDeletionEligibilityResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountDeleteService;
import co.jinear.core.service.account.AccountLogoutService;
import co.jinear.core.service.session.AccountAccessEndService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountDeleteManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_INFO_ID = "session-info-1";
    private static final String DELETION_TOKEN = "deletion-token-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AccountDeleteService accountDeleteService;
    @Mock
    private AccountLogoutService accountLogoutService;
    @Mock
    private AccountAccessEndService accountAccessEndService;
    @Mock
    private HttpServletRequest httpServletRequest;
    @Mock
    private HttpServletResponse httpServletResponse;

    private AccountDeleteManager accountDeleteManager;

    @BeforeEach
    void setUp() {
        accountDeleteManager = new AccountDeleteManager(
                sessionInfoService,
                accountDeleteService,
                accountLogoutService,
                accountAccessEndService
        );
    }

    @Test
    void should_send_account_delete_email_after_eligibility_is_validated() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        BaseResponse response = accountDeleteManager.sendAccountDeleteEmail();

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountDeleteService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(accountDeleteService).validateEligibility(ACCOUNT_ID);
        inOrder.verify(accountDeleteService).sendAccountDeleteConfirmationMail(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_send_account_delete_email_when_account_is_not_eligible() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(accountDeleteService).validateEligibility(ACCOUNT_ID);

        assertThatThrownBy(() -> accountDeleteManager.sendAccountDeleteEmail())
                .isInstanceOf(BusinessException.class);

        verify(accountDeleteService, never()).sendAccountDeleteConfirmationMail(anyString());
    }

    @Test
    void should_retrieve_eligibility_of_current_account() {
        AccountDeleteEligibilityDto accountDeleteEligibilityDto = new AccountDeleteEligibilityDto();
        accountDeleteEligibilityDto.setEligible(true);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(accountDeleteService.retrieveEligibility(ACCOUNT_ID)).thenReturn(accountDeleteEligibilityDto);

        AccountDeletionEligibilityResponse response = accountDeleteManager.checkEligibility();

        assertThat(response.getAccountDeleteEligibilityDto()).isSameAs(accountDeleteEligibilityDto);
    }

    @Test
    void should_confirm_delete_and_logout_current_session() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_INFO_ID);

        BaseResponse response = accountDeleteManager.confirmDelete(DELETION_TOKEN, httpServletRequest, httpServletResponse);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(accountDeleteService, accountAccessEndService, accountLogoutService);
        inOrder.verify(accountDeleteService).confirmDelete(DELETION_TOKEN, ACCOUNT_ID);
        inOrder.verify(accountAccessEndService).endAllBrowserSessionsAndConnections(ACCOUNT_ID, SessionEndReason.ACCOUNT_DELETED);
        inOrder.verify(accountLogoutService).logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_logout_when_delete_confirmation_fails() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(accountDeleteService).confirmDelete(DELETION_TOKEN, ACCOUNT_ID);

        assertThatThrownBy(() -> accountDeleteManager.confirmDelete(DELETION_TOKEN, httpServletRequest, httpServletResponse))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountAccessEndService, accountLogoutService);
    }

    @Test
    void should_delete_without_confirmation_and_logout_current_session() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_INFO_ID);

        BaseResponse response = accountDeleteManager.deleteWithoutConfirmation(httpServletRequest, httpServletResponse);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(accountDeleteService, accountAccessEndService, accountLogoutService);
        inOrder.verify(accountDeleteService).validateEligibilityAndAnonymize(ACCOUNT_ID);
        inOrder.verify(accountAccessEndService).endAllBrowserSessionsAndConnections(ACCOUNT_ID, SessionEndReason.ACCOUNT_DELETED);
        inOrder.verify(accountLogoutService).logout(ACCOUNT_ID, SESSION_INFO_ID, httpServletRequest, httpServletResponse);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_logout_when_account_is_not_eligible_for_delete_without_confirmation() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(accountDeleteService).validateEligibilityAndAnonymize(ACCOUNT_ID);

        assertThatThrownBy(() -> accountDeleteManager.deleteWithoutConfirmation(httpServletRequest, httpServletResponse))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountAccessEndService, accountLogoutService);
    }
}
