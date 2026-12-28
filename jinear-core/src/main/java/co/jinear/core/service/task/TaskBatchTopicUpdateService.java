package co.jinear.core.service.task;

import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskBatchTopicUpdateService {

    private final TaskBatchUpdateService taskBatchUpdateService;
    private final TaskLockService taskLockService;

    public List<ChangedTaskDto> setTopicOfEachTask(String performedBy, String performingAccountSessionId, List<TaskDto> taskDtosBeforeUpdate, String topicId) {
        taskLockService.lockTopicForTaskInitialization(topicId);
        try {
            return taskBatchUpdateService.updateTopicOfEachTaskWhileCallerHoldsTopicLock(performedBy, performingAccountSessionId, taskDtosBeforeUpdate, topicId);
        } finally {
            taskLockService.unlockTopicForTaskInitialization(topicId);
        }
    }

    public List<ChangedTaskDto> removeTopicOfEachTask(String performedBy, String performingAccountSessionId, List<TaskDto> taskDtosBeforeUpdate) {
        return taskBatchUpdateService.updateTopicOfEachTaskWhileCallerHoldsTopicLock(performedBy, performingAccountSessionId, taskDtosBeforeUpdate, null);
    }
}
