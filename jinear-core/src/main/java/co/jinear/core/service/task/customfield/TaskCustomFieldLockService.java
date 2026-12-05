package co.jinear.core.service.task.customfield;

import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldLockService {

    private final LockService lockService;

    @Retryable(includes = LockedException.class, maxRetries = 7, delay = 200, multiplier = 2, maxDelay = 3000)
    public void lockFieldDefinitionsOfWorkspace(String workspaceId) {
        log.info("Lock task custom fields has started. workspaceId: {}", workspaceId);
        lockService.lock(workspaceId, LockSourceType.TASK_CUSTOM_FIELD_DEFINITIONS_OF_WORKSPACE);
    }

    public void unlockFieldDefinitionsOfWorkspace(String workspaceId) {
        log.info("Unlock task custom fields has started. workspaceId: {}", workspaceId);
        lockService.unlock(workspaceId, LockSourceType.TASK_CUSTOM_FIELD_DEFINITIONS_OF_WORKSPACE);
    }

    @Retryable(includes = LockedException.class, maxRetries = 7, delay = 200, multiplier = 2, maxDelay = 3000)
    public void lockOptionsOfField(String taskCustomFieldId) {
        log.info("Lock task custom field options has started. taskCustomFieldId: {}", taskCustomFieldId);
        lockService.lock(taskCustomFieldId, LockSourceType.TASK_CUSTOM_FIELD_OPTIONS_OF_FIELD);
    }

    public void unlockOptionsOfField(String taskCustomFieldId) {
        log.info("Unlock task custom field options has started. taskCustomFieldId: {}", taskCustomFieldId);
        lockService.unlock(taskCustomFieldId, LockSourceType.TASK_CUSTOM_FIELD_OPTIONS_OF_FIELD);
    }

    @Retryable(includes = LockedException.class, maxRetries = 7, delay = 200, multiplier = 2, maxDelay = 3000)
    public void lockCustomFieldValuesOfTask(String taskId) {
        log.info("Lock task custom field values has started. taskId: {}", taskId);
        lockService.lock(taskId, LockSourceType.TASK_CUSTOM_FIELD_VALUES_OF_TASK);
    }

    public void unlockCustomFieldValuesOfTask(String taskId) {
        log.info("Unlock task custom field values has started. taskId: {}", taskId);
        lockService.unlock(taskId, LockSourceType.TASK_CUSTOM_FIELD_VALUES_OF_TASK);
    }
}
