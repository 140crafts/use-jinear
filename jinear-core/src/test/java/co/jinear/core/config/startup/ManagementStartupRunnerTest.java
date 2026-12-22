package co.jinear.core.config.startup;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.service.account.ManagementAccountOperationService;
import co.jinear.core.service.session.SessionStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.Set;

import static org.mockito.Mockito.when;

class ManagementStartupRunnerTest extends BaseTest {

    @Mock
    private ManagementAccountOperationService managementAccountOperationService;
    @Mock
    private SessionStateService sessionStateService;

    private ManagementStartupRunner managementStartupRunner;

    @BeforeEach
    void setUp() {
        managementStartupRunner = new ManagementStartupRunner(
                managementAccountOperationService,
                sessionStateService
        );
    }

    @Test
    void should_evict_session_states_of_old_and_new_admins_after_the_sync() throws Exception {
        when(managementAccountOperationService.retrieveAdminAccountIds()).thenReturn(Set.of("old-admin"), Set.of("new-admin"));

        managementStartupRunner.run(new DefaultApplicationArguments());

        InOrder inOrder = Mockito.inOrder(managementAccountOperationService, sessionStateService);
        inOrder.verify(managementAccountOperationService).syncAdminAccount();
        inOrder.verify(sessionStateService).evictSessionStatesOfAccount("old-admin");
        Mockito.verify(sessionStateService).evictSessionStatesOfAccount("new-admin");
    }
}
