package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class ProjectMemberOrderServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private ProjectMemberOrderOperationService projectMemberOrderOperationService;
    @Mock
    private ProjectMemberLockService projectMemberLockService;

    private ProjectMemberOrderService projectMemberOrderService;

    @BeforeEach
    void setUp() {
        projectMemberOrderService = new ProjectMemberOrderService(projectMemberOrderOperationService, projectMemberLockService);
    }

    @Test
    void should_change_order_inside_lock_of_account() {
        projectMemberOrderService.changeOrder(ACCOUNT_ID, PROJECT_ID, 2);

        InOrder inOrder = Mockito.inOrder(projectMemberLockService, projectMemberOrderOperationService);
        inOrder.verify(projectMemberLockService).lockMembershipOrdersOfAccount(ACCOUNT_ID);
        inOrder.verify(projectMemberOrderOperationService).changeOrder(ACCOUNT_ID, PROJECT_ID, 2);
        inOrder.verify(projectMemberLockService).unlockMembershipOrdersOfAccount(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_when_order_change_fails() {
        doThrow(new RuntimeException("failed")).when(projectMemberOrderOperationService).changeOrder(ACCOUNT_ID, PROJECT_ID, 2);

        assertThatThrownBy(() -> projectMemberOrderService.changeOrder(ACCOUNT_ID, PROJECT_ID, 2)).isInstanceOf(RuntimeException.class);

        verify(projectMemberLockService).unlockMembershipOrdersOfAccount(ACCOUNT_ID);
    }
}
