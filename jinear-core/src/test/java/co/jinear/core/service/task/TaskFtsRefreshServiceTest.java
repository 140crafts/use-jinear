package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.repository.cache.taskfts.TaskFtsDirtyStateRepository;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskFtsRefreshServiceTest extends BaseTest {

    private static final String REFRESH_SQL = "refresh materialized view concurrently mv_task_fts";
    private static final String REFRESH_LOCK_KEY = "mv-task-fts";

    @Mock
    private TaskFtsDirtyStateRepository taskFtsDirtyStateRepository;
    @Mock
    private LockService lockService;
    @Mock
    private JdbcTemplate jdbcTemplate;

    private TaskFtsRefreshService taskFtsRefreshService;

    @BeforeEach
    void setUp() {
        taskFtsRefreshService = new TaskFtsRefreshService(
                taskFtsDirtyStateRepository,
                lockService,
                jdbcTemplate
        );
    }

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void should_mark_dirty_at_once_outside_a_transaction() {
        taskFtsRefreshService.markDirty();

        verify(taskFtsDirtyStateRepository).markDirty();
    }

    @Test
    void should_mark_dirty_only_after_commit_inside_a_transaction() {
        TransactionSynchronizationManager.initSynchronization();

        taskFtsRefreshService.markDirty();

        verify(taskFtsDirtyStateRepository, never()).markDirty();
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);
        verify(taskFtsDirtyStateRepository).markDirty();
    }

    @Test
    void should_skip_refresh_when_index_is_not_dirty() {
        when(taskFtsDirtyStateRepository.isDirty()).thenReturn(false);

        taskFtsRefreshService.refreshIfDirty();

        verifyNoInteractions(lockService, jdbcTemplate);
    }

    @Test
    void should_clear_dirty_flag_refresh_view_and_release_lock_when_index_is_dirty() {
        when(taskFtsDirtyStateRepository.isDirty()).thenReturn(true);

        taskFtsRefreshService.refreshIfDirty();

        InOrder inOrder = inOrder(taskFtsDirtyStateRepository, lockService, jdbcTemplate);
        inOrder.verify(taskFtsDirtyStateRepository).isDirty();
        inOrder.verify(lockService).lock(REFRESH_LOCK_KEY, LockSourceType.TASK_FTS_REFRESH);
        inOrder.verify(taskFtsDirtyStateRepository).clearDirty();
        inOrder.verify(jdbcTemplate).execute(REFRESH_SQL);
        inOrder.verify(lockService).unlock(REFRESH_LOCK_KEY, LockSourceType.TASK_FTS_REFRESH);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_skip_refresh_when_another_refresh_holds_the_lock() {
        when(taskFtsDirtyStateRepository.isDirty()).thenReturn(true);
        doThrow(new LockedException(LockSourceType.TASK_FTS_REFRESH, REFRESH_LOCK_KEY)).when(lockService).lock(REFRESH_LOCK_KEY, LockSourceType.TASK_FTS_REFRESH);

        taskFtsRefreshService.refreshIfDirty();

        verify(taskFtsDirtyStateRepository, never()).clearDirty();
        verify(lockService, never()).unlock(REFRESH_LOCK_KEY, LockSourceType.TASK_FTS_REFRESH);
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void should_mark_dirty_again_and_release_lock_when_refresh_fails() {
        when(taskFtsDirtyStateRepository.isDirty()).thenReturn(true);
        doThrow(new DataAccessResourceFailureException("database is down")).when(jdbcTemplate).execute(REFRESH_SQL);

        taskFtsRefreshService.refreshIfDirty();

        InOrder inOrder = inOrder(taskFtsDirtyStateRepository, lockService, jdbcTemplate);
        inOrder.verify(taskFtsDirtyStateRepository).clearDirty();
        inOrder.verify(jdbcTemplate).execute(REFRESH_SQL);
        inOrder.verify(taskFtsDirtyStateRepository).markDirty();
        inOrder.verify(lockService).unlock(REFRESH_LOCK_KEY, LockSourceType.TASK_FTS_REFRESH);
    }
}
