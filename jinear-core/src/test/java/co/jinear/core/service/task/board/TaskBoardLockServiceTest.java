package co.jinear.core.service.task.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;

class TaskBoardLockServiceTest extends BaseTest {

    private static final String BOARD_ID = "board-1";

    @Mock
    private LockService lockService;

    private TaskBoardLockService taskBoardLockService;

    @BeforeEach
    void setUp() {
        taskBoardLockService = new TaskBoardLockService(lockService);
    }

    @Test
    void should_lock_board_with_task_board_edit_source() {
        taskBoardLockService.lockTaskBoardForUpdate(BOARD_ID);

        Mockito.verify(lockService).lock(BOARD_ID, LockSourceType.TASK_BOARD_EDIT);
        Mockito.verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_board_with_task_board_edit_source() {
        taskBoardLockService.unlockTaskBoardForUpdate(BOARD_ID);

        Mockito.verify(lockService).unlock(BOARD_ID, LockSourceType.TASK_BOARD_EDIT);
        Mockito.verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_propagate_locked_exception_when_board_is_locked() {
        doThrow(new LockedException(LockSourceType.TASK_BOARD_EDIT, BOARD_ID)).when(lockService).lock(BOARD_ID, LockSourceType.TASK_BOARD_EDIT);

        assertThatThrownBy(() -> taskBoardLockService.lockTaskBoardForUpdate(BOARD_ID))
                .isInstanceOf(LockedException.class);
    }
}
