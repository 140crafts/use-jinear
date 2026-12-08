package co.jinear.core.service.task;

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

class TaskLockServiceTest extends BaseTest {

    private static final String TOPIC_ID = "topic-1";

    @Mock
    private LockService lockService;

    private TaskLockService taskLockService;

    @BeforeEach
    void setUp() {
        taskLockService = new TaskLockService(lockService);
    }

    @Test
    void should_lock_topic_for_task_initialization() {
        taskLockService.lockTopicForTaskInitialization(TOPIC_ID);

        verify(lockService).lock(TOPIC_ID, LockSourceType.TOPIC_TASK_INIT);
    }

    @Test
    void should_throw_exception_when_topic_is_already_locked() {
        doThrow(new LockedException(LockSourceType.TOPIC_TASK_INIT, TOPIC_ID)).when(lockService).lock(TOPIC_ID, LockSourceType.TOPIC_TASK_INIT);

        assertThatThrownBy(() -> taskLockService.lockTopicForTaskInitialization(TOPIC_ID))
                .isInstanceOf(LockedException.class);
    }

    @Test
    void should_unlock_topic_for_task_initialization() {
        taskLockService.unlockTopicForTaskInitialization(TOPIC_ID);

        verify(lockService).unlock(TOPIC_ID, LockSourceType.TOPIC_TASK_INIT);
    }
}
