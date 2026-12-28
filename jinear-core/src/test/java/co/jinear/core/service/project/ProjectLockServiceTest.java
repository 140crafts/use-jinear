package co.jinear.core.service.project;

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

class ProjectLockServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";

    @Mock
    private LockService lockService;

    private ProjectLockService projectLockService;

    @BeforeEach
    void setUp() {
        projectLockService = new ProjectLockService(lockService);
    }

    @Test
    void should_lock_project_with_task_init_source() {
        projectLockService.lockProjectForTaskInitialization(PROJECT_ID);

        verify(lockService).lock(PROJECT_ID, LockSourceType.PROJECT_TASK_INIT);
    }

    @Test
    void should_pass_locked_exception_to_caller_without_proxy() {
        doThrow(new LockedException(LockSourceType.PROJECT_TASK_INIT, PROJECT_ID)).when(lockService).lock(PROJECT_ID, LockSourceType.PROJECT_TASK_INIT);

        assertThatThrownBy(() -> projectLockService.lockProjectForTaskInitialization(PROJECT_ID))
                .isInstanceOf(LockedException.class);
    }

    @Test
    void should_unlock_project_with_task_init_source() {
        projectLockService.unlockProjectForTaskInitialization(PROJECT_ID);

        verify(lockService).unlock(PROJECT_ID, LockSourceType.PROJECT_TASK_INIT);
    }
}
