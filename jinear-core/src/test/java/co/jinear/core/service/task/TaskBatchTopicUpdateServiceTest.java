package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskBatchTopicUpdateServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TOPIC_ID = "topic-1";
    private static final List<TaskDto> TASK_DTOS = List.of(new TaskDto());

    @Mock
    private TaskBatchUpdateService taskBatchUpdateService;
    @Mock
    private TaskLockService taskLockService;

    private TaskBatchTopicUpdateService taskBatchTopicUpdateService;

    @BeforeEach
    void setUp() {
        taskBatchTopicUpdateService = new TaskBatchTopicUpdateService(taskBatchUpdateService, taskLockService);
    }

    @Test
    void should_hold_topic_lock_until_the_whole_batch_is_saved() {
        List<ChangedTaskDto> changedTasks = List.of(new ChangedTaskDto());
        when(taskBatchUpdateService.updateTopicOfEachTaskWhileCallerHoldsTopicLock(ACCOUNT_ID, SESSION_ID, TASK_DTOS, TOPIC_ID)).thenReturn(changedTasks);

        List<ChangedTaskDto> result = taskBatchTopicUpdateService.setTopicOfEachTask(ACCOUNT_ID, SESSION_ID, TASK_DTOS, TOPIC_ID);

        assertThat(result).isSameAs(changedTasks);
        InOrder inOrder = inOrder(taskLockService, taskBatchUpdateService);
        inOrder.verify(taskLockService).lockTopicForTaskInitialization(TOPIC_ID);
        inOrder.verify(taskBatchUpdateService).updateTopicOfEachTaskWhileCallerHoldsTopicLock(ACCOUNT_ID, SESSION_ID, TASK_DTOS, TOPIC_ID);
        inOrder.verify(taskLockService).unlockTopicForTaskInitialization(TOPIC_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_topic_when_batch_fails() {
        when(taskBatchUpdateService.updateTopicOfEachTaskWhileCallerHoldsTopicLock(ACCOUNT_ID, SESSION_ID, TASK_DTOS, TOPIC_ID)).thenThrow(new IllegalStateException("db is down"));

        assertThatThrownBy(() -> taskBatchTopicUpdateService.setTopicOfEachTask(ACCOUNT_ID, SESSION_ID, TASK_DTOS, TOPIC_ID))
                .isInstanceOf(IllegalStateException.class);

        verify(taskLockService).unlockTopicForTaskInitialization(TOPIC_ID);
    }

    @Test
    void should_remove_topic_without_lock() {
        taskBatchTopicUpdateService.removeTopicOfEachTask(ACCOUNT_ID, SESSION_ID, TASK_DTOS);

        verify(taskBatchUpdateService).updateTopicOfEachTaskWhileCallerHoldsTopicLock(ACCOUNT_ID, SESSION_ID, TASK_DTOS, null);
        verifyNoInteractions(taskLockService);
    }
}
