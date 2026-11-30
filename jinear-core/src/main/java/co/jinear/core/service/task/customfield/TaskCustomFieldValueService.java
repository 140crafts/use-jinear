package co.jinear.core.service.task.customfield;

import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldValueService {

    private final TaskCustomFieldValueOperationService taskCustomFieldValueOperationService;
    private final TaskCustomFieldLockService taskCustomFieldLockService;

    public void replaceValuesOfTaskField(String taskId, TaskCustomFieldValueVo taskCustomFieldValueVo, String performingAccountId) {
        taskCustomFieldLockService.lockCustomFieldValuesOfTask(taskId);
        try {
            taskCustomFieldValueOperationService.replaceValuesOfTaskField(taskId, taskCustomFieldValueVo, performingAccountId);
        } finally {
            taskCustomFieldLockService.unlockCustomFieldValuesOfTask(taskId);
        }
    }

    public void clearValuesOfTaskField(String taskId, String taskCustomFieldId, String performingAccountId) {
        taskCustomFieldLockService.lockCustomFieldValuesOfTask(taskId);
        try {
            taskCustomFieldValueOperationService.clearValuesOfTaskField(taskId, taskCustomFieldId, performingAccountId);
        } finally {
            taskCustomFieldLockService.unlockCustomFieldValuesOfTask(taskId);
        }
    }
}
