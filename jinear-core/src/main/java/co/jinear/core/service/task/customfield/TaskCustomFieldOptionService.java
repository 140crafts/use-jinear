package co.jinear.core.service.task.customfield;

import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldOptionService {

    private final TaskCustomFieldOptionOperationService taskCustomFieldOptionOperationService;
    private final TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;
    private final TaskCustomFieldLockService taskCustomFieldLockService;

    public TaskCustomFieldOptionDto initializeOption(String taskCustomFieldId, TaskCustomFieldOptionVo taskCustomFieldOptionVo) {
        taskCustomFieldLockService.lockOptionsOfField(taskCustomFieldId);
        try {
            return taskCustomFieldOptionOperationService.initializeOption(taskCustomFieldId, taskCustomFieldOptionVo);
        } finally {
            taskCustomFieldLockService.unlockOptionsOfField(taskCustomFieldId);
        }
    }

    public TaskCustomFieldOptionDto updateLabelAndColor(String taskCustomFieldOptionId, TaskCustomFieldOptionVo taskCustomFieldOptionVo) {
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = taskCustomFieldOptionRetrieveService.retrieveActiveOption(taskCustomFieldOptionId);
        String taskCustomFieldId = taskCustomFieldOptionDto.getTaskCustomFieldId();
        taskCustomFieldLockService.lockOptionsOfField(taskCustomFieldId);
        try {
            return taskCustomFieldOptionOperationService.updateLabelAndColor(taskCustomFieldOptionId, taskCustomFieldOptionVo);
        } finally {
            taskCustomFieldLockService.unlockOptionsOfField(taskCustomFieldId);
        }
    }

    public void removeOptionKeepingTaskValues(String taskCustomFieldOptionId, String performingAccountId) {
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = taskCustomFieldOptionRetrieveService.retrieveActiveOption(taskCustomFieldOptionId);
        String taskCustomFieldId = taskCustomFieldOptionDto.getTaskCustomFieldId();
        taskCustomFieldLockService.lockOptionsOfField(taskCustomFieldId);
        try {
            taskCustomFieldOptionOperationService.removeOptionKeepingTaskValues(taskCustomFieldOptionId, performingAccountId);
        } finally {
            taskCustomFieldLockService.unlockOptionsOfField(taskCustomFieldId);
        }
    }

    public void reorderOptionsOfField(String taskCustomFieldId, List<String> orderedTaskCustomFieldOptionIds) {
        taskCustomFieldLockService.lockOptionsOfField(taskCustomFieldId);
        try {
            taskCustomFieldOptionOperationService.reorderOptionsOfField(taskCustomFieldId, orderedTaskCustomFieldOptionIds);
        } finally {
            taskCustomFieldLockService.unlockOptionsOfField(taskCustomFieldId);
        }
    }
}
