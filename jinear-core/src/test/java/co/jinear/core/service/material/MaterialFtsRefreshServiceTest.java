package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.repository.cache.materialfts.MaterialFtsDirtyStateRepository;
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

class MaterialFtsRefreshServiceTest extends BaseTest {

    private static final String REFRESH_SQL = "refresh materialized view concurrently mv_material_fts";
    private static final String REFRESH_LOCK_KEY = "mv-material-fts";

    @Mock
    private MaterialFtsDirtyStateRepository materialFtsDirtyStateRepository;
    @Mock
    private LockService lockService;
    @Mock
    private JdbcTemplate jdbcTemplate;

    private MaterialFtsRefreshService materialFtsRefreshService;

    @BeforeEach
    void setUp() {
        materialFtsRefreshService = new MaterialFtsRefreshService(
                materialFtsDirtyStateRepository,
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
        materialFtsRefreshService.markDirty();

        verify(materialFtsDirtyStateRepository).markDirty();
    }

    @Test
    void should_mark_dirty_only_after_commit_inside_a_transaction() {
        TransactionSynchronizationManager.initSynchronization();

        materialFtsRefreshService.markDirty();

        verify(materialFtsDirtyStateRepository, never()).markDirty();
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);
        verify(materialFtsDirtyStateRepository).markDirty();
    }

    @Test
    void should_skip_refresh_when_index_is_not_dirty() {
        when(materialFtsDirtyStateRepository.isDirty()).thenReturn(false);

        materialFtsRefreshService.refreshIfDirty();

        verifyNoInteractions(lockService, jdbcTemplate);
    }

    @Test
    void should_clear_dirty_flag_refresh_view_and_release_lock_when_index_is_dirty() {
        when(materialFtsDirtyStateRepository.isDirty()).thenReturn(true);

        materialFtsRefreshService.refreshIfDirty();

        InOrder inOrder = inOrder(materialFtsDirtyStateRepository, lockService, jdbcTemplate);
        inOrder.verify(materialFtsDirtyStateRepository).isDirty();
        inOrder.verify(lockService).lock(REFRESH_LOCK_KEY, LockSourceType.MATERIAL_FTS_REFRESH);
        inOrder.verify(materialFtsDirtyStateRepository).clearDirty();
        inOrder.verify(jdbcTemplate).execute(REFRESH_SQL);
        inOrder.verify(lockService).unlock(REFRESH_LOCK_KEY, LockSourceType.MATERIAL_FTS_REFRESH);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_skip_refresh_when_another_refresh_holds_the_lock() {
        when(materialFtsDirtyStateRepository.isDirty()).thenReturn(true);
        doThrow(new LockedException(LockSourceType.MATERIAL_FTS_REFRESH, REFRESH_LOCK_KEY)).when(lockService).lock(REFRESH_LOCK_KEY, LockSourceType.MATERIAL_FTS_REFRESH);

        materialFtsRefreshService.refreshIfDirty();

        verify(materialFtsDirtyStateRepository, never()).clearDirty();
        verify(lockService, never()).unlock(REFRESH_LOCK_KEY, LockSourceType.MATERIAL_FTS_REFRESH);
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void should_mark_dirty_again_and_release_lock_when_refresh_fails() {
        when(materialFtsDirtyStateRepository.isDirty()).thenReturn(true);
        doThrow(new DataAccessResourceFailureException("database is down")).when(jdbcTemplate).execute(REFRESH_SQL);

        materialFtsRefreshService.refreshIfDirty();

        InOrder inOrder = inOrder(materialFtsDirtyStateRepository, lockService, jdbcTemplate);
        inOrder.verify(materialFtsDirtyStateRepository).clearDirty();
        inOrder.verify(jdbcTemplate).execute(REFRESH_SQL);
        inOrder.verify(materialFtsDirtyStateRepository).markDirty();
        inOrder.verify(lockService).unlock(REFRESH_LOCK_KEY, LockSourceType.MATERIAL_FTS_REFRESH);
    }
}
