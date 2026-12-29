package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class ProjectMemberLockServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private LockService lockService;

    private ProjectMemberLockService projectMemberLockService;

    @BeforeEach
    void setUp() {
        projectMemberLockService = new ProjectMemberLockService(lockService);
    }

    @Test
    void should_lock_membership_orders_of_account() {
        projectMemberLockService.lockMembershipOrdersOfAccount(ACCOUNT_ID);

        verify(lockService).lock(ACCOUNT_ID, LockSourceType.PROJECT_MEMBERSHIP_ORDERS_OF_ACCOUNT);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_membership_orders_of_account() {
        projectMemberLockService.unlockMembershipOrdersOfAccount(ACCOUNT_ID);

        verify(lockService).unlock(ACCOUNT_ID, LockSourceType.PROJECT_MEMBERSHIP_ORDERS_OF_ACCOUNT);
        verifyNoMoreInteractions(lockService);
    }
}
