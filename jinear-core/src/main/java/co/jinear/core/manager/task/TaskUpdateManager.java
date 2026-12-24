package co.jinear.core.manager.task;

import co.jinear.core.converter.task.TaskDatesUpdateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.project.MilestoneDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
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
import co.jinear.core.service.project.MilestoneRetrieveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.task.TaskUpdateService;
import co.jinear.core.service.task.collaborator.TaskCollaboratorService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.system.util.ZonedDateHelper;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.internal.util.StringHelper;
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
    private final TeamAccessValidator teamAccessValidator;
    private final TaskAccessValidator taskAccessValidator;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskUpdateService taskUpdateService;
    private final TaskActivityService taskActivityService;
    private final TopicRetrieveService topicRetrieveService;
    private final TaskDatesUpdateVoConverter taskDatesUpdateVoConverter;
    private final AccountRetrieveService accountRetrieveService;
    private final PassiveService passiveService;
    private final ProjectRetrieveService projectRetrieveService;
    private final MilestoneRetrieveService milestoneRetrieveService;
    private final TaskCollaboratorService taskCollaboratorService;
    private final TaskTeamVisibilityMaskService taskTeamVisibilityMaskService;
    private final TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;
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
        validateWorkflowStatusIsInTaskTeam(taskDtoBeforeUpdate, workflowStatusId);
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
        validateTaskAndTopicIsInSameTeam(taskDtoBeforeUpdate, topicId);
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
        taskActivityService.initializeDatesUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    public TaskResponse updateTaskAssignee(String taskId, TaskAssigneeUpdateRequest taskAssigneeUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);
        validateNewAssigneeIsWorkspaceMemberAndTeamMember(taskDtoBeforeUpdate, taskAssigneeUpdateRequest);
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

    public TaskResponse updateTaskProjectAndMilestone(String taskId, TaskProjectAndMilestoneUpdateRequest taskProjectAndMilestoneUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = validateAccess(taskId, currentAccountId);

        validateAtLeastProjectOrMilestoneChanged(taskProjectAndMilestoneUpdateRequest, taskDtoBeforeUpdate);
        validateProjectIdAndMilestoneIdRelation(taskProjectAndMilestoneUpdateRequest);
        validateProjectAndTaskWorkspaceAndTeams(taskProjectAndMilestoneUpdateRequest, taskDtoBeforeUpdate);

        log.info("Update task project has started. accountId: {}, taskId: {}, taskProjectAndMilestoneUpdateRequest: {}", currentAccountId, taskId, taskProjectAndMilestoneUpdateRequest);
        TaskDto taskDto = taskUpdateService.updateTaskProjectAndMilestone(taskId, taskProjectAndMilestoneUpdateRequest.getProjectId(), taskProjectAndMilestoneUpdateRequest.getMilestoneId());

        if (!StringUtils.equalsIgnoreCase(taskDtoBeforeUpdate.getProjectId(), taskDto.getProjectId())) {
            taskActivityService.initializeTaskProjectAssignmentUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto);
        }
        if (!StringUtils.equalsIgnoreCase(taskDtoBeforeUpdate.getMilestoneId(), taskDto.getMilestoneId())) {
            taskActivityService.initializeTaskMilestoneAssignmentUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoBeforeUpdate, taskDto);
        }
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDto);
    }

    private void validateAtLeastProjectOrMilestoneChanged(TaskProjectAndMilestoneUpdateRequest taskProjectAndMilestoneUpdateRequest, TaskDto taskDtoBeforeUpdate) {
        if (StringUtils.equalsIgnoreCase(taskDtoBeforeUpdate.getProjectId(), taskProjectAndMilestoneUpdateRequest.getProjectId()) && StringUtils.equalsIgnoreCase(taskDtoBeforeUpdate.getMilestoneId(), taskProjectAndMilestoneUpdateRequest.getMilestoneId())) {
            throw new BusinessException();
        }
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
            teamAccessValidator.validateAllHasTeamAccess(accountIds, taskDto.getTeamId());
        }
        return taskDto;
    }

    private void validateWorkflowStatusIsInTaskTeam(TaskDto taskDto, String workflowStatusId) {
        TeamWorkflowStatusDto workflowStatus = teamWorkflowStatusRetrieveService.retrieve(workflowStatusId);
        boolean isInTaskTeam = taskDto.getTeamId().equals(workflowStatus.getTeamId());
        if (!isInTaskTeam) {
            throw new BusinessException("task.workflow-status.not-in-task-team");
        }
    }

    private void validateTaskAndTopicIsInSameTeam(TaskDto taskDto, String topicId) {
        String taskTeamId = taskDto.getTeamId();
        if (Objects.nonNull(topicId)) {
            topicRetrieveService.retrieveOptional(topicId)
                    .map(TopicDto::getTeamId)
                    .filter(taskTeamId::equalsIgnoreCase)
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
        TaskDto taskWithHiddenRelationsMasked = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(accountId, taskDto);
        TaskResponse taskResponse = new TaskResponse();
        taskResponse.setTaskDto(taskWithHiddenRelationsMasked);
        return taskResponse;
    }

    private void validateNewAssigneeIsWorkspaceMemberAndTeamMember(TaskDto taskDto, TaskAssigneeUpdateRequest taskAssigneeUpdateRequest) {
        Optional.of(taskAssigneeUpdateRequest)
                .map(TaskAssigneeUpdateRequest::getAssigneeId)
                .ifPresent(newAssignee -> validateIsWorkspaceMemberAndTeamMember(taskDto, newAssignee));
    }

    private void validateIsWorkspaceMemberAndTeamMember(TaskDto taskDto, String accountId) {
        workspaceValidator.validateHasAccess(accountId, taskDto.getWorkspaceId());
        teamAccessValidator.validateTeamMember(accountId, taskDto.getTeamId());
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

    private void validateProjectIdAndMilestoneIdRelation(TaskProjectAndMilestoneUpdateRequest taskProjectAndMilestoneUpdateRequest) {
        if (StringHelper.isEmpty(taskProjectAndMilestoneUpdateRequest.getProjectId()) && StringHelper.isNotEmpty(taskProjectAndMilestoneUpdateRequest.getMilestoneId())) {
            throw new BusinessException();
        }
        Optional.of(taskProjectAndMilestoneUpdateRequest)
                .map(TaskProjectAndMilestoneUpdateRequest::getMilestoneId)
                .map(milestoneRetrieveService::retrieve)
                .map(MilestoneDto::getProjectId)
                .ifPresent(milestonesProjectId -> {
                    if (!milestonesProjectId.equals(taskProjectAndMilestoneUpdateRequest.getProjectId())) {
                        throw new BusinessException();
                    }
                });
    }

    private void validateProjectAndTaskWorkspaceAndTeams(TaskProjectAndMilestoneUpdateRequest taskProjectAndMilestoneUpdateRequest, TaskDto taskDtoBeforeUpdate) {
        Optional.of(taskProjectAndMilestoneUpdateRequest)
                .map(TaskProjectAndMilestoneUpdateRequest::getProjectId)
                .filter(StringUtils::isNotBlank)
                .map(projectRetrieveService::retrieve)
                .ifPresent(projectDto -> {
                    validateTaskAndProjectWorkspaceIdsAreSame(taskDtoBeforeUpdate.getWorkspaceId(), projectDto);
                    validateTaskTeamWithinProjectTeams(taskDtoBeforeUpdate.getTeamId(), projectDto);
                });
    }

    private void validateTaskAndProjectWorkspaceIdsAreSame(String taskWorkspaceId, ProjectDto projectDto) {
        if (!taskWorkspaceId.equalsIgnoreCase(projectDto.getWorkspaceId())) {
            throw new NoAccessException();
        }
    }

    private void validateTaskTeamWithinProjectTeams(String taskTeamId, ProjectDto projectDto) {
        boolean hasTaskTeamIsInProjectTeams = projectDto
                .getProjectTeams()
                .stream()
                .anyMatch(projectTeamDto -> projectTeamDto.getTeamId().equals(taskTeamId));
        log.info("Validate task team within project teams: {}, taskTeamId: {}", hasTaskTeamIsInProjectTeams, taskTeamId);
        if (!hasTaskTeamIsInProjectTeams) {
            throw new BusinessException("project.assign-task.task-team-not-in-project-teams");
        }
    }
}
