package co.jinear.core.manager.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.management.InstanceFlagOperationRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.management.InstanceFlagListingResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.management.InstanceFlagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class InstanceFlagRetrieveManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private InstanceFlagService instanceFlagService;

    private InstanceFlagRetrieveManager instanceFlagRetrieveManager;

    @BeforeEach
    void setUp() {
        instanceFlagRetrieveManager = new InstanceFlagRetrieveManager(sessionInfoService, instanceFlagService);
    }

    @Test
    void should_retrieve_all_flags_for_an_anonymous_visitor() {
        Map<InstanceFlagType, Object> flags = Map.of(InstanceFlagType.MCP_SERVER, Boolean.TRUE);
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(null);
        when(instanceFlagService.retrieveAll()).thenReturn(flags);

        InstanceFlagListingResponse response = instanceFlagRetrieveManager.retrieveAll();

        assertThat(response.getInstanceFlagTypeObjectMap()).isEqualTo(flags);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, instanceFlagService);
        inOrder.verify(sessionInfoService).currentAccountIdInclAnonymous();
        inOrder.verify(instanceFlagService).retrieveAll();
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_set_flag_value() {
        InstanceFlagOperationRequest request = new InstanceFlagOperationRequest();
        request.setInstanceFlagType(InstanceFlagType.MCP_SERVER);
        request.setValue(Boolean.TRUE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        BaseResponse response = instanceFlagRetrieveManager.set(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, instanceFlagService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(instanceFlagService).set(InstanceFlagType.MCP_SERVER, Boolean.TRUE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_pass_the_exception_of_the_flag_service_to_the_caller() {
        InstanceFlagOperationRequest request = new InstanceFlagOperationRequest();
        request.setInstanceFlagType(InstanceFlagType.MCP_SERVER);
        request.setValue("yes");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("common.error.system.validation-fail")).when(instanceFlagService).set(InstanceFlagType.MCP_SERVER, "yes");

        assertThatThrownBy(() -> instanceFlagRetrieveManager.set(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.system.validation-fail");
    }
}
