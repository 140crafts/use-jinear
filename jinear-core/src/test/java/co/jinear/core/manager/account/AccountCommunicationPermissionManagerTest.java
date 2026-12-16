package co.jinear.core.manager.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.SetCommunicationPermissionsRequestConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.request.account.SetCommunicationPermissionsRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountCommunicationPermissionsResponse;
import co.jinear.core.model.vo.account.UpdateAccountCommunicationPermissionsVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountCommunicationPermissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountCommunicationPermissionManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private SetCommunicationPermissionsRequestConverter setCommunicationPermissionsRequestConverter;
    @Mock
    private AccountCommunicationPermissionService accountCommunicationPermissionService;

    private AccountCommunicationPermissionManager accountCommunicationPermissionManager;

    @BeforeEach
    void setUp() {
        accountCommunicationPermissionManager = new AccountCommunicationPermissionManager(
                sessionInfoService,
                setCommunicationPermissionsRequestConverter,
                accountCommunicationPermissionService
        );
    }

    @Test
    void should_retrieve_permissions_of_current_account() {
        AccountCommunicationPermissionDto accountCommunicationPermissionDto = new AccountCommunicationPermissionDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(accountCommunicationPermissionService.retrieve(ACCOUNT_ID)).thenReturn(accountCommunicationPermissionDto);

        AccountCommunicationPermissionsResponse response = accountCommunicationPermissionManager.retrievePermissions();

        assertThat(response.getAccountCommunicationPermissionDto()).isSameAs(accountCommunicationPermissionDto);
    }

    @Test
    void should_set_permissions_of_current_account() {
        SetCommunicationPermissionsRequest request = new SetCommunicationPermissionsRequest();
        UpdateAccountCommunicationPermissionsVo updateAccountCommunicationPermissionsVo = new UpdateAccountCommunicationPermissionsVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(setCommunicationPermissionsRequestConverter.convert(ACCOUNT_ID, request)).thenReturn(updateAccountCommunicationPermissionsVo);

        BaseResponse response = accountCommunicationPermissionManager.setPermissions(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, setCommunicationPermissionsRequestConverter, accountCommunicationPermissionService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(setCommunicationPermissionsRequestConverter).convert(ACCOUNT_ID, request);
        inOrder.verify(accountCommunicationPermissionService).update(updateAccountCommunicationPermissionsVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_there_is_no_current_account() {
        SetCommunicationPermissionsRequest request = new SetCommunicationPermissionsRequest();
        when(sessionInfoService.currentAccountId()).thenThrow(new BusinessException());

        assertThatThrownBy(() -> accountCommunicationPermissionManager.setPermissions(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(setCommunicationPermissionsRequestConverter, accountCommunicationPermissionService);
    }
}
