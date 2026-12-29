package co.jinear.core.service.task.quickfilter;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class TaskQuickFilterLockServiceTest extends BaseTest {

    @Mock
    private LockService lockService;

    private TaskQuickFilterLockService taskQuickFilterLockService;

    @BeforeEach
    void setUp() {
        taskQuickFilterLockService = new TaskQuickFilterLockService(lockService);
    }

    @Test
    void should_lock_quick_filters_of_project() {
        taskQuickFilterLockService.lockQuickFiltersOfProject("project-1");

        verify(lockService).lock("project-1", LockSourceType.TASK_QUICK_FILTERS_OF_PROJECT);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_quick_filters_of_project() {
        taskQuickFilterLockService.unlockQuickFiltersOfProject("project-1");

        verify(lockService).unlock("project-1", LockSourceType.TASK_QUICK_FILTERS_OF_PROJECT);
        verifyNoMoreInteractions(lockService);
    }
}
