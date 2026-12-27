package co.jinear.core.manager.task;

import co.jinear.core.converter.task.TaskDatesUpdateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.task.*;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.TaskAssigneeUpdateVo;
import co.jinear.core.model.vo.task.TaskDatesUpdateVo;
import co.jinear.core.model.vo.task.TaskDescriptionUpdateVo;
import co.jinear.core.model.vo.task.TaskTitleUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.mention.TaskMentionService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskUpdateService;
import co.jinear.core.service.task.collaborator.TaskCollaboratorService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.system.util.ZonedDateHelper;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskUpdateManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;
    private final TaskAccessValidator taskAccessValidator;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskUpdateService taskUpdateService;
    private final TaskActivityService taskActivityService;
    private final TopicRetrieveService topicRetrieveService;
    private final TaskDatesUpdateVoConverter taskDatesUpdateVoConverter;
    private final AccountRetrieveService accountRetrieveService;
    private final PassiveService passiveService;
    private final TaskCollaboratorService taskCollaboratorService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    private final ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    private final TaskMentionService taskMentionService;

    public BaseResponse updateTaskTitle(String taskId, TaskUpdateTitleRequest taskUpdateTitleRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);
        log.info("Update task description has started. accountId: {}", currentAccountId);
        TaskTitleUpdateVo taskTitleUpdateVo = mapRequest(taskId, taskUpdateTitleRequest);
        TaskDto taskDtoAfterUpdate = taskUpdateService.updateTaskTitle(taskTitleUpdateVo);
        taskActivityService.initializeEditTitleActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        return new BaseResponse();
    }

    public BaseResponse updateTaskDescription(String taskId, TaskUpdateDescriptionRequest taskUpdateDescriptionRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);
        log.info("Update task description has started. accountId: {}", currentAccountId);
        TaskDescriptionUpdateVo taskDescriptionUpdateVo = mapRequest(taskId, taskUpdateDescriptionRequest);
        TaskDto taskDtoAfterUpdate = taskUpdateService.updateTaskDescription(taskDescriptionUpdateVo);
        taskActivityService.initializeEditDescriptionActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        taskMentionService.saveAndNotifyMentionsAddedToDescription(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        return new BaseResponse();
    }

    public TaskResponse updateTaskWorkflowStatus(String taskId, String workflowStatusId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);
        validateWorkflowStatusIsInTaskProject(taskDtoBeforeUpdate, workflowStatusId);
        log.info("Update task workflow status has started. accountId: {}, taskId: {}, newWorkflowStatusId: {}", currentAccountId, taskId, workflowStatusId);
        UpdateTaskWorkflowDto updateTaskWorkflowDto = taskUpdateService.updateTaskWorkflow(taskId, workflowStatusId);
        TaskDto taskDto = updateTaskWorkflowDto.getTaskDto();
        taskActivityService.initializeStatusUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto);
        assignRemindersPassiveIdOwnershipIfExists(currentAccountId, updateTaskWorkflowDto);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    public TaskResponse updateTaskTopic(String taskId, String topicId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);
        validateTaskAndTopicIsInSameProject(taskDtoBeforeUpdate, topicId);
        log.info("Update task topic has started. accountId: {}, taskId: {}, topicId: {}", currentAccountId, taskId, topicId);
        TaskDto taskDto = taskUpdateService.updateTaskTopic(taskId, topicId);
        taskActivityService.initializeTopicUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    public TaskResponse removeTaskTopic(String taskId) {
        return updateTaskTopic(taskId, null);
    }

    public TaskResponse updateTaskDates(String taskId, TaskDateUpdateRequest taskDateUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);
        PlainAccountProfileDto accountDto = accountRetrieveService.retrievePlainAccountProfile(currentAccountId);
        validateDueDateIsAfterAssignedDate(taskDateUpdateRequest, accountDto.getTimeZone());
        log.info("Update task dates has started. accountId: {}, taskId: {}", currentAccountId, taskId);
        TaskDatesUpdateVo taskDatesUpdateVo = taskDatesUpdateVoConverter.map(taskDateUpdateRequest, taskId);
        TaskDto taskDto = taskUpdateService.updateTaskDates(taskDatesUpdateVo);
        taskActivityService.initializeDatesUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto, accountDto.getTimeZone());
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    public TaskResponse updateTaskAssignee(String taskId, TaskAssigneeUpdateRequest taskAssigneeUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);
        validateNewAssigneeIsWorkspaceMemberAndProjectMember(taskDtoBeforeUpdate, taskAssigneeUpdateRequest);
        log.info("Update task assignee has started. accountId: {}, taskId: {}, taskAssigneeUpdateRequest: {}", currentAccountId, taskId, taskAssigneeUpdateRequest);
        TaskAssigneeUpdateVo taskAssigneeUpdateVo = taskDatesUpdateVoConverter.map(taskAssigneeUpdateRequest, taskId);
        TaskDto taskDto = taskUpdateService.updateTaskAssignee(taskAssigneeUpdateVo);
        taskActivityService.initializeAssigneeUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    public TaskResponse updateTaskCollaborators(String taskId, TaskCollaboratorUpdateRequest taskCollaboratorUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        validateAccess(taskId, currentAccountId);
        TaskDto taskDtoBeforeUpdate = validateAllHasAccess(taskId, taskCollaboratorUpdateRequest.getCollaboratorIds());
        log.info("Update task collaborators has started. currentAccountId: {}, taskId: {}, taskCollaboratorUpdateRequest: {}", currentAccountId, taskId, taskCollaboratorUpdateRequest);
        taskCollaboratorService.upsertTaskCollaborators(taskId, taskCollaboratorUpdateRequest.getCollaboratorIds());
        TaskDto taskDto = taskRetrieveService.retrieve(taskId);
        taskActivityService.initializeCollaboratorUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    private TaskDto validateAccess(String taskId, String currentAccountId) {
        TaskDto taskDto = taskRetrieveService.retrieve(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        return taskDto;
    }

    private TaskDto validateAllHasAccess(String taskId, List<String> accountIds) {
        TaskDto taskDto = taskRetrieveService.retrieve(taskId);
        if (Objects.nonNull(accountIds) && !accountIds.isEmpty()) {
            workspaceValidator.validateAllHasAccess(accountIds, taskDto.getWorkspaceId());
            projectAccessValidator.validateAllHasProjectAccess(accountIds, taskDto.getProjectId());
        }
        return taskDto;
    }

    private void validateWorkflowStatusIsInTaskProject(TaskDto taskDto, String workflowStatusId) {
        ProjectWorkflowStatusDto workflowStatus = projectWorkflowStatusRetrieveService.retrieve(workflowStatusId);
        boolean isInTaskProject = taskDto.getProjectId().equals(workflowStatus.getProjectId());
        if (!isInTaskProject) {
            throw new BusinessException("task.workflow-status.not-in-task-project");
        }
    }

    private void validateTaskAndTopicIsInSameProject(TaskDto taskDto, String topicId) {
        String taskProjectId = taskDto.getProjectId();
        if (Objects.nonNull(topicId)) {
            topicRetrieveService.retrieveOptional(topicId)
                    .map(TopicDto::getProjectId)
                    .filter(taskProjectId::equalsIgnoreCase)
                    .orElseThrow(NoAccessException::new);
        }
    }

    private TaskDescriptionUpdateVo mapRequest(String taskId, TaskUpdateDescriptionRequest taskUpdateDescriptionRequest) {
        TaskDescriptionUpdateVo taskDescriptionUpdateVo = new TaskDescriptionUpdateVo();
        taskDescriptionUpdateVo.setTaskId(taskId);
        taskDescriptionUpdateVo.setDescription(taskUpdateDescriptionRequest.getDescription());
        return taskDescriptionUpdateVo;
    }

    private TaskTitleUpdateVo mapRequest(String taskId, TaskUpdateTitleRequest taskUpdateTitleRequest) {
        TaskTitleUpdateVo taskTitleUpdateVo = new TaskTitleUpdateVo();
        taskTitleUpdateVo.setTaskId(taskId);
        taskTitleUpdateVo.setTitle(taskUpdateTitleRequest.getTitle());
        return taskTitleUpdateVo;
    }

    private TaskResponse mapResponseWithRelationsHiddenFromAccountMasked(String accountId, TaskDto taskDto) {
        TaskDto taskWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(accountId, taskDto);
        TaskResponse taskResponse = new TaskResponse();
        taskResponse.setTaskDto(taskWithHiddenRelationsMasked);
        return taskResponse;
    }

    private void validateNewAssigneeIsWorkspaceMemberAndProjectMember(TaskDto taskDto, TaskAssigneeUpdateRequest taskAssigneeUpdateRequest) {
        Optional.of(taskAssigneeUpdateRequest)
                .map(TaskAssigneeUpdateRequest::getAssigneeId)
                .ifPresent(newAssignee -> validateIsWorkspaceMemberAndProjectMember(taskDto, newAssignee));
    }

    private void validateIsWorkspaceMemberAndProjectMember(TaskDto taskDto, String accountId) {
        workspaceValidator.validateHasAccess(accountId, taskDto.getWorkspaceId());
        projectAccessValidator.validateProjectMember(accountId, taskDto.getProjectId());
    }

    private void validateDueDateIsAfterAssignedDate(TaskDateUpdateRequest taskDateUpdateRequest, String timeZone) {
        ZonedDateTime assignedDate = Optional.of(taskDateUpdateRequest)
                .map(TaskDateUpdateRequest::getAssignedDate)
                .map(date -> ZonedDateHelper.atTimeZone(date, timeZone))
                .orElse(null);
        ZonedDateTime dueDate = Optional.of(taskDateUpdateRequest)
                .map(TaskDateUpdateRequest::getDueDate)
                .map(date -> ZonedDateHelper.atTimeZone(date, timeZone))
                .orElse(null);
        if (Objects.isNull(assignedDate) || Objects.isNull(dueDate)) {
            return;
        }

        boolean isSameDay = checkIfDueDateAndAssignedDateIsSameDay(assignedDate, dueDate);
        boolean isDueDatePrecise = Boolean.TRUE.equals(taskDateUpdateRequest.getHasPreciseDueDate());
        boolean isDueDateNotPreciseAndBothDatesAreSameDay = isSameDay && !isDueDatePrecise;
        boolean isAssignedDateAfter = assignedDate.isAfter(dueDate);
        if (isAssignedDateAfter && !isDueDateNotPreciseAndBothDatesAreSameDay) {
            throw new BusinessException("task.reminder.due-date-not-future");
        }
    }

    private boolean checkIfDueDateAndAssignedDateIsSameDay(ZonedDateTime assignedDate, ZonedDateTime dueDate) {
        if (Objects.nonNull(assignedDate) && Objects.nonNull(dueDate)) {
            return dueDate.truncatedTo(ChronoUnit.DAYS).equals(assignedDate.truncatedTo(ChronoUnit.DAYS));
        }
        return false;
    }

    private void assignRemindersPassiveIdOwnershipIfExists(String currentAccountId, UpdateTaskWorkflowDto updateTaskWorkflowDto) {
        if (Objects.nonNull(updateTaskWorkflowDto.getRemindersPassiveId())) {
            passiveService.assignOwnership(updateTaskWorkflowDto.getRemindersPassiveId(), currentAccountId);
        }
    }

}
