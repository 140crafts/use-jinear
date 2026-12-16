package co.jinear.core.service.task.customfield;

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

class TaskCustomFieldLockServiceTest extends BaseTest {

    @Mock
    private LockService lockService;

    private TaskCustomFieldLockService taskCustomFieldLockService;

    @BeforeEach
    void setUp() {
        taskCustomFieldLockService = new TaskCustomFieldLockService(lockService);
    }

    @Test
    void should_lock_field_definitions_of_workspace() {
        taskCustomFieldLockService.lockFieldDefinitionsOfWorkspace("workspace-1");

        verify(lockService).lock("workspace-1", LockSourceType.TASK_CUSTOM_FIELD_DEFINITIONS_OF_WORKSPACE);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_field_definitions_of_workspace() {
        taskCustomFieldLockService.unlockFieldDefinitionsOfWorkspace("workspace-1");

        verify(lockService).unlock("workspace-1", LockSourceType.TASK_CUSTOM_FIELD_DEFINITIONS_OF_WORKSPACE);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_lock_options_of_field() {
        taskCustomFieldLockService.lockOptionsOfField("field-1");

        verify(lockService).lock("field-1", LockSourceType.TASK_CUSTOM_FIELD_OPTIONS_OF_FIELD);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_options_of_field() {
        taskCustomFieldLockService.unlockOptionsOfField("field-1");

        verify(lockService).unlock("field-1", LockSourceType.TASK_CUSTOM_FIELD_OPTIONS_OF_FIELD);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_lock_custom_field_values_of_task() {
        taskCustomFieldLockService.lockCustomFieldValuesOfTask("task-1");

        verify(lockService).lock("task-1", LockSourceType.TASK_CUSTOM_FIELD_VALUES_OF_TASK);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_custom_field_values_of_task() {
        taskCustomFieldLockService.unlockCustomFieldValuesOfTask("task-1");

        verify(lockService).unlock("task-1", LockSourceType.TASK_CUSTOM_FIELD_VALUES_OF_TASK);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_pass_locked_exception_of_lock_service_to_caller() {
        doThrow(new LockedException(LockSourceType.TASK_CUSTOM_FIELD_VALUES_OF_TASK, "task-1")).when(lockService).lock("task-1", LockSourceType.TASK_CUSTOM_FIELD_VALUES_OF_TASK);

        assertThatThrownBy(() -> taskCustomFieldLockService.lockCustomFieldValuesOfTask("task-1"))
                .isInstanceOf(LockedException.class);
    }
}
