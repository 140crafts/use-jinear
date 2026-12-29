package co.jinear.core.manager.task;

import co.jinear.core.converter.task.TaskDatesUpdateVoConverter;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.request.task.TaskBatchAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchDatesUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchTopicUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchWorkflowStatusUpdateRequest;
import co.jinear.core.model.request.task.TaskIdWithDatesUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.vo.task.NotifySubscribersOfChangedTasksVo;
import co.jinear.core.model.vo.task.TaskDatesUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.task.TaskBatchTopicUpdateService;
import co.jinear.core.service.task.TaskBatchUpdateService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.taskreachout.TaskReachOutService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskUpdateValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskBatchUpdateManager {

    private final SessionInfoService sessionInfoService;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskAccessValidator taskAccessValidator;
    private final TaskUpdateValidator taskUpdateValidator;
    private final TaskBatchUpdateService taskBatchUpdateService;
    private final TaskBatchTopicUpdateService taskBatchTopicUpdateService;
    private final TaskReachOutService taskReachOutService;
    private final TaskDatesUpdateVoConverter taskDatesUpdateVoConverter;
    private final AccountRetrieveService accountRetrieveService;

    public BaseResponse updateWorkflowStatusOfEachTask(TaskBatchWorkflowStatusUpdateRequest request) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        String workflowStatusId = request.getWorkflowStatusId();
        List<TaskDto> taskDtos = retrieveTasksAndValidateAccess(currentAccountId, request.getWorkspaceId(), Set.copyOf(request.getTaskIds()));
        taskUpdateValidator.validateWorkflowStatusIsInEachTaskProject(workflowStatusId, projectIdsOf(taskDtos));
        log.info("Update workflow status of each task has started. accountId: {}, request: {}", currentAccountId, request);
        List<TaskDto> taskDtosWithOtherWorkflowStatus = filterTasksWithOtherValue(taskDtos, TaskDto::getWorkflowStatusId, workflowStatusId);
        List<ChangedTaskDto> changedTasks = taskBatchUpdateService.updateWorkflowStatusOfEachTask(currentAccountId, currentAccountSessionId, taskDtosWithOtherWorkflowStatus, workflowStatusId);
        notifySubscribers(changedTasks, currentAccountSessionId);
        return new BaseResponse();
    }

    public BaseResponse updateTopicOfEachTask(TaskBatchTopicUpdateRequest request) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        String topicId = request.getTopicId();
        List<TaskDto> taskDtos = retrieveTasksAndValidateAccess(currentAccountId, request.getWorkspaceId(), Set.copyOf(request.getTaskIds()));
        if (Objects.nonNull(topicId)) {
            taskUpdateValidator.validateTopicIsInEachTaskProject(topicId, projectIdsOf(taskDtos));
        }
        log.info("Update topic of each task has started. accountId: {}, request: {}", currentAccountId, request);
        List<TaskDto> taskDtosWithOtherTopic = filterTasksWithOtherValue(taskDtos, TaskDto::getTopicId, topicId);
        List<ChangedTaskDto> changedTasks = setOrRemoveTopicOfEachTask(currentAccountId, currentAccountSessionId, taskDtosWithOtherTopic, topicId);
        notifySubscribers(changedTasks, currentAccountSessionId);
        return new BaseResponse();
    }

    public BaseResponse updateAssigneeOfEachTask(TaskBatchAssigneeUpdateRequest request) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        String assigneeId = request.getAssigneeId();
        List<TaskDto> taskDtos = retrieveTasksAndValidateAccess(currentAccountId, request.getWorkspaceId(), Set.copyOf(request.getTaskIds()));
        if (Objects.nonNull(assigneeId)) {
            taskUpdateValidator.validateAssigneeIsWorkspaceMemberAndMemberOfEachTaskProject(assigneeId, request.getWorkspaceId(), projectIdsOf(taskDtos));
        }
        log.info("Update assignee of each task has started. accountId: {}, request: {}", currentAccountId, request);
        List<TaskDto> taskDtosWithOtherAssignee = filterTasksWithOtherValue(taskDtos, TaskDto::getAssignedTo, assigneeId);
        List<ChangedTaskDto> changedTasks = taskBatchUpdateService.updateAssigneeOfEachTask(currentAccountId, currentAccountSessionId, taskDtosWithOtherAssignee, assigneeId);
        notifySubscribers(changedTasks, currentAccountSessionId);
        return new BaseResponse();
    }

    public BaseResponse updateDatesOfEachTask(TaskBatchDatesUpdateRequest request) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        Set<String> taskIds = retrieveTaskIdsAndValidateEachIsGivenOnce(request.getDatesOfTasks());
        List<TaskDto> taskDtos = retrieveTasksAndValidateAccess(currentAccountId, request.getWorkspaceId(), taskIds);
        PlainAccountProfileDto accountDto = accountRetrieveService.retrievePlainAccountProfile(currentAccountId);
        String timeZone = accountDto.getTimeZone();
        request.getDatesOfTasks().forEach(datesOfTask -> taskUpdateValidator.validateDueDateIsAfterAssignedDate(datesOfTask, timeZone));
        log.info("Update dates of each task has started. accountId: {}, request: {}", currentAccountId, request);
        List<TaskDatesUpdateVo> taskDatesUpdateVos = request.getDatesOfTasks()
                .stream()
                .map(datesOfTask -> taskDatesUpdateVoConverter.map(datesOfTask, datesOfTask.getTaskId()))
                .toList();
        List<ChangedTaskDto> changedTasks = taskBatchUpdateService.updateDatesOfEachTask(currentAccountId, currentAccountSessionId, taskDtos, taskDatesUpdateVos, timeZone);
        notifySubscribers(changedTasks, currentAccountSessionId);
        return new BaseResponse();
    }

    private List<TaskDto> retrieveTasksAndValidateAccess(String currentAccountId, String workspaceId, Set<String> taskIds) {
        List<TaskDto> taskDtos = taskRetrieveService.retrieveEachPlainOrderedByTaskId(workspaceId, taskIds);
        taskAccessValidator.validateAccessToEachTaskOfWorkspace(currentAccountId, workspaceId, taskDtos);
        return taskDtos;
    }

    private Set<String> retrieveTaskIdsAndValidateEachIsGivenOnce(List<TaskIdWithDatesUpdateRequest> datesOfTasks) {
        Set<String> taskIds = datesOfTasks.stream()
                .map(TaskIdWithDatesUpdateRequest::getTaskId)
                .collect(Collectors.toSet());
        if (taskIds.size() != datesOfTasks.size()) {
            throw new NotValidException("task.batch-update.task-given-more-than-once");
        }
        return taskIds;
    }

    private Set<String> projectIdsOf(List<TaskDto> taskDtos) {
        return taskDtos.stream()
                .map(TaskDto::getProjectId)
                .collect(Collectors.toSet());
    }

    private List<TaskDto> filterTasksWithOtherValue(List<TaskDto> taskDtos, Function<TaskDto, String> valueOfTask, String newValue) {
        return taskDtos.stream()
                .filter(taskDto -> !Objects.equals(valueOfTask.apply(taskDto), newValue))
                .toList();
    }

    private List<ChangedTaskDto> setOrRemoveTopicOfEachTask(String currentAccountId, String currentAccountSessionId, List<TaskDto> taskDtos, String topicId) {
        if (Objects.isNull(topicId)) {
            return taskBatchTopicUpdateService.removeTopicOfEachTask(currentAccountId, currentAccountSessionId, taskDtos);
        }
        return taskBatchTopicUpdateService.setTopicOfEachTask(currentAccountId, currentAccountSessionId, taskDtos, topicId);
    }

    private void notifySubscribers(List<ChangedTaskDto> updatedTasks, String currentAccountSessionId) {
        List<ChangedTaskDto> tasksWithActivity = updatedTasks.stream()
                .filter(updatedTask -> !updatedTask.getWorkspaceActivityTypes().isEmpty())
                .toList();
        if (tasksWithActivity.isEmpty()) {
            return;
        }
        NotifySubscribersOfChangedTasksVo notifySubscribersOfChangedTasksVo = new NotifySubscribersOfChangedTasksVo();
        notifySubscribersOfChangedTasksVo.setChangedTasks(tasksWithActivity);
        notifySubscribersOfChangedTasksVo.setPerformingAccountSessionId(currentAccountSessionId);
        taskReachOutService.notifySubscribersOfChangedTasks(notifySubscribersOfChangedTasksVo);
    }
}
