package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;

class TaskCustomFieldValueServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String FIELD_ID = "field-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskCustomFieldValueOperationService taskCustomFieldValueOperationService;
    @Mock
    private TaskCustomFieldLockService taskCustomFieldLockService;

    private TaskCustomFieldValueService taskCustomFieldValueService;

    @BeforeEach
    void setUp() {
        taskCustomFieldValueService = new TaskCustomFieldValueService(
                taskCustomFieldValueOperationService,
                taskCustomFieldLockService
        );
    }

    @Test
    void should_replace_values_inside_lock_of_task_values() {
        TaskCustomFieldValueVo vo = new TaskCustomFieldValueVo();

        taskCustomFieldValueService.replaceValuesOfTaskField(TASK_ID, vo, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(taskCustomFieldLockService, taskCustomFieldValueOperationService);
        inOrder.verify(taskCustomFieldLockService).lockCustomFieldValuesOfTask(TASK_ID);
        inOrder.verify(taskCustomFieldValueOperationService).replaceValuesOfTaskField(TASK_ID, vo, ACCOUNT_ID);
        inOrder.verify(taskCustomFieldLockService).unlockCustomFieldValuesOfTask(TASK_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_task_values_when_replacing_values_fails() {
        TaskCustomFieldValueVo vo = new TaskCustomFieldValueVo();
        doThrow(new RuntimeException("failed")).when(taskCustomFieldValueOperationService).replaceValuesOfTaskField(TASK_ID, vo, ACCOUNT_ID);

        assertThatThrownBy(() -> taskCustomFieldValueService.replaceValuesOfTaskField(TASK_ID, vo, ACCOUNT_ID)).isInstanceOf(RuntimeException.class);

        Mockito.verify(taskCustomFieldLockService).unlockCustomFieldValuesOfTask(TASK_ID);
    }

    @Test
    void should_not_replace_values_or_unlock_when_task_values_lock_is_not_taken() {
        doThrow(new RuntimeException("locked")).when(taskCustomFieldLockService).lockCustomFieldValuesOfTask(TASK_ID);

        assertThatThrownBy(() -> taskCustomFieldValueService.replaceValuesOfTaskField(TASK_ID, new TaskCustomFieldValueVo(), ACCOUNT_ID)).isInstanceOf(RuntimeException.class);

        Mockito.verifyNoInteractions(taskCustomFieldValueOperationService);
        Mockito.verify(taskCustomFieldLockService, Mockito.never()).unlockCustomFieldValuesOfTask(TASK_ID);
    }

    @Test
    void should_clear_values_inside_lock_of_task_values() {
        taskCustomFieldValueService.clearValuesOfTaskField(TASK_ID, FIELD_ID, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(taskCustomFieldLockService, taskCustomFieldValueOperationService);
        inOrder.verify(taskCustomFieldLockService).lockCustomFieldValuesOfTask(TASK_ID);
        inOrder.verify(taskCustomFieldValueOperationService).clearValuesOfTaskField(TASK_ID, FIELD_ID, ACCOUNT_ID);
        inOrder.verify(taskCustomFieldLockService).unlockCustomFieldValuesOfTask(TASK_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_task_values_when_clearing_values_fails() {
        doThrow(new RuntimeException("failed")).when(taskCustomFieldValueOperationService).clearValuesOfTaskField(TASK_ID, FIELD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskCustomFieldValueService.clearValuesOfTaskField(TASK_ID, FIELD_ID, ACCOUNT_ID)).isInstanceOf(RuntimeException.class);

        Mockito.verify(taskCustomFieldLockService).unlockCustomFieldValuesOfTask(TASK_ID);
    }
}
