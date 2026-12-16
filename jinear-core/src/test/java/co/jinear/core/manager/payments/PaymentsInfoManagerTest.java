package co.jinear.core.manager.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.payments.SubscriptionInfoDto;
import co.jinear.core.model.response.payments.RetrieveSubscriptionInfoResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.payments.PaymentsInfoRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentsInfoManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private PaymentsInfoRetrieveService paymentsInfoRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;

    private PaymentsInfoManager paymentsInfoManager;

    @BeforeEach
    void setUp() {
        paymentsInfoManager = new PaymentsInfoManager(paymentsInfoRetrieveService, sessionInfoService, workspaceValidator);
    }

    @Test
    void should_retrieve_subscription_info_after_workspace_access_is_validated() {
        SubscriptionInfoDto subscriptionInfoDto = new SubscriptionInfoDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(paymentsInfoRetrieveService.retrieveSubscriptionInfo(WORKSPACE_ID)).thenReturn(subscriptionInfoDto);

        RetrieveSubscriptionInfoResponse response = paymentsInfoManager.retrieveSubscriptionInfo(WORKSPACE_ID);

        assertThat(response.getSubscriptionInfoDto()).isSameAs(subscriptionInfoDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, paymentsInfoRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(paymentsInfoRetrieveService).retrieveSubscriptionInfo(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_subscription_info_when_account_is_not_a_workspace_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> paymentsInfoManager.retrieveSubscriptionInfo(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(paymentsInfoRetrieveService);
    }

    @Test
    void should_pass_not_found_of_the_retrieve_service_to_the_caller() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(paymentsInfoRetrieveService.retrieveSubscriptionInfo(WORKSPACE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> paymentsInfoManager.retrieveSubscriptionInfo(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }
}
