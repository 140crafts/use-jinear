package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.repository.cache.notefts.NoteFtsDirtyStateRepository;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteFtsRefreshServiceTest extends BaseTest {

    private static final String REFRESH_FTS_MV_SQL = "refresh materialized view concurrently mv_note_fts";
    private static final String REFRESH_TASK_LINK_MV_SQL = "refresh materialized view concurrently mv_note_task_link";
    private static final String REFRESH_LOCK_KEY = "mv-note-fts";

    @Mock
    private NoteFtsDirtyStateRepository noteFtsDirtyStateRepository;
    @Mock
    private LockService lockService;
    @Mock
    private JdbcTemplate jdbcTemplate;

    private NoteFtsRefreshService noteFtsRefreshService;

    @BeforeEach
    void setUp() {
        noteFtsRefreshService = new NoteFtsRefreshService(
                noteFtsDirtyStateRepository,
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
        noteFtsRefreshService.markDirty();

        verify(noteFtsDirtyStateRepository).markDirty();
    }

    @Test
    void should_mark_dirty_only_after_commit_inside_a_transaction() {
        TransactionSynchronizationManager.initSynchronization();

        noteFtsRefreshService.markDirty();

        verify(noteFtsDirtyStateRepository, never()).markDirty();
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);
        verify(noteFtsDirtyStateRepository).markDirty();
    }

    @Test
    void should_skip_refresh_when_index_is_not_dirty() {
        when(noteFtsDirtyStateRepository.isDirty()).thenReturn(false);

        noteFtsRefreshService.refreshIfDirty();

        verifyNoInteractions(lockService, jdbcTemplate);
    }

    @Test
    void should_clear_dirty_flag_and_refresh_both_views_under_the_refresh_lock() {
        when(noteFtsDirtyStateRepository.isDirty()).thenReturn(true);

        noteFtsRefreshService.refreshIfDirty();

        InOrder inOrder = Mockito.inOrder(noteFtsDirtyStateRepository, lockService, jdbcTemplate);
        inOrder.verify(noteFtsDirtyStateRepository).isDirty();
        inOrder.verify(lockService).lock(REFRESH_LOCK_KEY, LockSourceType.NOTE_FTS_REFRESH);
        inOrder.verify(noteFtsDirtyStateRepository).clearDirty();
        inOrder.verify(jdbcTemplate).execute(REFRESH_FTS_MV_SQL);
        inOrder.verify(jdbcTemplate).execute(REFRESH_TASK_LINK_MV_SQL);
        inOrder.verify(lockService).unlock(REFRESH_LOCK_KEY, LockSourceType.NOTE_FTS_REFRESH);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_skip_refresh_when_another_refresh_holds_the_lock() {
        when(noteFtsDirtyStateRepository.isDirty()).thenReturn(true);
        doThrow(new LockedException(LockSourceType.NOTE_FTS_REFRESH, REFRESH_LOCK_KEY)).when(lockService).lock(REFRESH_LOCK_KEY, LockSourceType.NOTE_FTS_REFRESH);

        noteFtsRefreshService.refreshIfDirty();

        verify(noteFtsDirtyStateRepository, never()).clearDirty();
        verify(lockService, never()).unlock(REFRESH_LOCK_KEY, LockSourceType.NOTE_FTS_REFRESH);
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void should_mark_dirty_again_and_release_the_lock_when_refresh_fails() {
        when(noteFtsDirtyStateRepository.isDirty()).thenReturn(true);
        doThrow(new DataAccessResourceFailureException("connection lost")).when(jdbcTemplate).execute(REFRESH_FTS_MV_SQL);

        noteFtsRefreshService.refreshIfDirty();

        InOrder inOrder = Mockito.inOrder(noteFtsDirtyStateRepository, lockService, jdbcTemplate);
        inOrder.verify(noteFtsDirtyStateRepository).clearDirty();
        inOrder.verify(jdbcTemplate).execute(REFRESH_FTS_MV_SQL);
        inOrder.verify(noteFtsDirtyStateRepository).markDirty();
        inOrder.verify(lockService).unlock(REFRESH_LOCK_KEY, LockSourceType.NOTE_FTS_REFRESH);
        verify(jdbcTemplate, never()).execute(REFRESH_TASK_LINK_MV_SQL);
    }
}
