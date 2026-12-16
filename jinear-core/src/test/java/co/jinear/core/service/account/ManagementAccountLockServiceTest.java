package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class ManagementAccountLockServiceTest extends BaseTest {

    private static final String SINGLETON_LOCK_KEY = "";

    @Mock
    private LockService lockService;

    private ManagementAccountLockService managementAccountLockService;

    @BeforeEach
    void setUp() {
        managementAccountLockService = new ManagementAccountLockService(lockService);
    }

    @Test
    void should_lock_admin_account_sync_with_single_key() {
        managementAccountLockService.lockForManagementAccountRoleSync();

        verify(lockService).lock(SINGLETON_LOCK_KEY, LockSourceType.MANAGEMENT_ADMIN_ACCOUNT_SYNC);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_admin_account_sync_with_single_key() {
        managementAccountLockService.unlockForManagementAccountRoleSync();

        verify(lockService).unlock(SINGLETON_LOCK_KEY, LockSourceType.MANAGEMENT_ADMIN_ACCOUNT_SYNC);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_pass_locked_exception_through_when_sync_is_running() {
        doThrow(new LockedException(LockSourceType.MANAGEMENT_ADMIN_ACCOUNT_SYNC, SINGLETON_LOCK_KEY))
                .when(lockService).lock(SINGLETON_LOCK_KEY, LockSourceType.MANAGEMENT_ADMIN_ACCOUNT_SYNC);

        assertThatThrownBy(() -> managementAccountLockService.lockForManagementAccountRoleSync())
                .isInstanceOf(LockedException.class);
    }
}
