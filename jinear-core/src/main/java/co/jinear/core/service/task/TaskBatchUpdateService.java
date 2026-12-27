package co.jinear.core.service.task;

import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.task.TaskAssigneeUpdateVo;
import co.jinear.core.model.vo.task.TaskDatesUpdateVo;
import co.jinear.core.service.passive.PassiveService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskBatchUpdateService {

    private final TaskUpdateService taskUpdateService;
    private final TaskActivityService taskActivityService;
    private final PassiveService passiveService;

    @Transactional
    public List<ChangedTaskDto> updateWorkflowStatusOfEachTask(String performedBy, String performingAccountSessionId, List<TaskDto> taskDtosBeforeUpdate, String workflowStatusId) {
        log.info("Update workflow status of each task has started. performedBy: {}, taskCount: {}, workflowStatusId: {}", performedBy, taskDtosBeforeUpdate.size(), workflowStatusId);
        return taskDtosBeforeUpdate.stream()
                .map(taskDtoBeforeUpdate -> updateWorkflowStatus(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, workflowStatusId))
                .toList();
    }

    @Transactional
    public List<ChangedTaskDto> updateTopicOfEachTaskWhileCallerHoldsTopicLock(String performedBy, String performingAccountSessionId, List<TaskDto> taskDtosBeforeUpdate, String topicId) {
        log.info("Update topic of each task has started. performedBy: {}, taskCount: {}, topicId: {}", performedBy, taskDtosBeforeUpdate.size(), topicId);
        return taskDtosBeforeUpdate.stream()
                .map(taskDtoBeforeUpdate -> updateTopic(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, topicId))
                .toList();
    }

    @Transactional
    public List<ChangedTaskDto> updateAssigneeOfEachTask(String performedBy, String performingAccountSessionId, List<TaskDto> taskDtosBeforeUpdate, String assigneeId) {
        log.info("Update assignee of each task has started. performedBy: {}, taskCount: {}, assigneeId: {}", performedBy, taskDtosBeforeUpdate.size(), assigneeId);
        return taskDtosBeforeUpdate.stream()
                .map(taskDtoBeforeUpdate -> updateAssignee(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, assigneeId))
                .toList();
    }

    @Transactional
    public List<ChangedTaskDto> updateDatesOfEachTask(String performedBy, String performingAccountSessionId, List<TaskDto> taskDtosBeforeUpdate, List<TaskDatesUpdateVo> taskDatesUpdateVos, String performerTimeZone) {
        log.info("Update dates of each task has started. performedBy: {}, taskCount: {}", performedBy, taskDtosBeforeUpdate.size());
        Map<String, TaskDatesUpdateVo> taskDatesUpdateVoByTaskId = taskDatesUpdateVos.stream()
                .collect(Collectors.toMap(TaskDatesUpdateVo::getTaskId, Function.identity()));
        return taskDtosBeforeUpdate.stream()
                .map(taskDtoBeforeUpdate -> updateDates(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, taskDatesUpdateVoByTaskId.get(taskDtoBeforeUpdate.getTaskId()), performerTimeZone))
                .toList();
    }

    private ChangedTaskDto updateWorkflowStatus(String performedBy, String performingAccountSessionId, TaskDto taskDtoBeforeUpdate, String workflowStatusId) {
        UpdateTaskWorkflowDto updateTaskWorkflowDto = taskUpdateService.updateTaskWorkflow(taskDtoBeforeUpdate.getTaskId(), workflowStatusId);
        Optional.ofNullable(updateTaskWorkflowDto.getRemindersPassiveId())
                .ifPresent(remindersPassiveId -> passiveService.assignOwnership(remindersPassiveId, performedBy));
        TaskDto taskDtoAfterUpdate = updateTaskWorkflowDto.getTaskDto();
        WorkspaceActivityType activityType = taskActivityService.initializeStatusUpdateActivityWithoutNotification(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        return new ChangedTaskDto(taskDtoAfterUpdate, List.of(activityType));
    }

    private ChangedTaskDto updateTopic(String performedBy, String performingAccountSessionId, TaskDto taskDtoBeforeUpdate, String topicId) {
        TaskDto taskDtoAfterUpdate = taskUpdateService.updateTaskTopicWhileCallerHoldsTopicLock(taskDtoBeforeUpdate.getTaskId(), topicId);
        WorkspaceActivityType activityType = taskActivityService.initializeTopicUpdateActivityWithoutNotification(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        return new ChangedTaskDto(taskDtoAfterUpdate, List.of(activityType));
    }

    private ChangedTaskDto updateAssignee(String performedBy, String performingAccountSessionId, TaskDto taskDtoBeforeUpdate, String assigneeId) {
        TaskAssigneeUpdateVo taskAssigneeUpdateVo = new TaskAssigneeUpdateVo();
        taskAssigneeUpdateVo.setTaskId(taskDtoBeforeUpdate.getTaskId());
        taskAssigneeUpdateVo.setAssigneeId(assigneeId);
        TaskDto taskDtoAfterUpdate = taskUpdateService.updateTaskAssignee(taskAssigneeUpdateVo);
        WorkspaceActivityType activityType = taskActivityService.initializeAssigneeUpdateActivityWithoutNotification(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        return new ChangedTaskDto(taskDtoAfterUpdate, List.of(activityType));
    }

    private ChangedTaskDto updateDates(String performedBy, String performingAccountSessionId, TaskDto taskDtoBeforeUpdate, TaskDatesUpdateVo taskDatesUpdateVo, String performerTimeZone) {
        TaskDto taskDtoAfterUpdate = taskUpdateService.updateTaskDates(taskDatesUpdateVo);
        List<WorkspaceActivityType> activityTypes = taskActivityService.initializeDatesUpdateActivitiesWithoutNotification(performedBy, performingAccountSessionId, taskDtoBeforeUpdate, taskDtoAfterUpdate, performerTimeZone);
        return new ChangedTaskDto(taskDtoAfterUpdate, activityTypes);
    }
}
