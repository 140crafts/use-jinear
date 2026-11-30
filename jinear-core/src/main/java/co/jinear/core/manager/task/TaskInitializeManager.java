package co.jinear.core.manager.task;

import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.converter.task.TaskInitializeVoConverter;
import co.jinear.core.converter.task.TaskUrlConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.request.task.TaskInitializeReminderRequest;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.InitializeTaskRemindersVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.validator.project.MilestoneValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.internal.util.StringHelper;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskInitializeManager {

    private final TaskInitializeService taskInitializeService;
    private final TeamRetrieveService teamRetrieveService;
    private final WorkspaceRetrieveService workspaceRetrieveService;
    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final TeamAccessValidator teamAccessValidator;
    private final TaskInitializeVoConverter taskInitializeVoConverter;
    private final TaskUrlConverter taskUrlConverter;
    private final TaskActivityService taskActivityService;
    private final TaskBoardAccessValidator taskBoardAccessValidator;
    private final TaskRetrieveService taskRetrieveService;
    private final TopicRetrieveService topicRetrieveService;
    private final ProjectAccessValidator projectAccessValidator;
    private final MilestoneValidator milestoneValidator;
    private final TaskReminderOperationService taskReminderOperationService;
    private final ReminderConverter reminderConverter;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    private final TaskCustomFieldValueValidator taskCustomFieldValueValidator;
    private final TaskCustomFieldVoConverter taskCustomFieldVoConverter;

    public TaskResponse initializeTask(TaskInitializeRequest taskInitializeRequest) {
        String currentAccount = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();

        validateWorkspaceAccess(currentAccount, taskInitializeRequest);
        validateTeamExistenceAndState(taskInitializeRequest);
        validateTeamAccess(currentAccount, taskInitializeRequest);
        validateDueDateIsAfterAssignedDate(taskInitializeRequest.getAssignedDate(), taskInitializeRequest.getDueDate());
        validateTaskBoardAccess(taskInitializeRequest, currentAccount);
        validateSubtaskAndNewTaskIsInSameTeamAndWorkspace(taskInitializeRequest);
        validateTopicAndNewTaskIsInSameTeamAndWorkspace(taskInitializeRequest);
        validateProjectAndMilestoneId(taskInitializeRequest, currentAccount);
        validateAssigneeHasTeamAndWorkflowAccess(taskInitializeRequest);
        validateAllCollaboratorsHasTeamAndWorkspaceAccess(taskInitializeRequest);
        validateReminderHasItsTaskDates(taskInitializeRequest);
        validateCustomFieldValuesAndRequiredFields(taskInitializeRequest);

        log.info("Initialize task has started. currentAccount: {}", currentAccount);
        TaskInitializeVo taskInitializeVo = taskInitializeVoConverter.map(taskInitializeRequest);
        taskInitializeVo.setOwnerId(currentAccount);
        TaskDto initializedTask = taskInitializeService.initializeTask(taskInitializeVo);
        retrieveAndSetTeamDto(initializedTask);
        retrieveAndSetWorkspaceDto(initializedTask);
        fillTaskUrl(initializedTask);
        taskActivityService.initializeNewTaskActivity(currentAccount, currentAccountSessionId, initializedTask);
        initializeTaskBoardActivity(taskInitializeRequest, currentAccount, currentAccountSessionId, initializedTask);
        initializeReminders(taskInitializeRequest, currentAccount, initializedTask);
        return mapResponse(initializedTask);
    }

    private void validateCustomFieldValuesAndRequiredFields(TaskInitializeRequest taskInitializeRequest) {
        List<TaskInitializeCustomFieldValueRequest> customFieldValueRequests = Optional.ofNullable(taskInitializeRequest.getCustomFieldValues()).orElseGet(List::of);
        List<TaskCustomFieldValueVo> customFieldValues = taskCustomFieldVoConverter.mapAll(customFieldValueRequests);
        List<TaskCustomFieldDto> workspaceAndTeamFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(taskInitializeRequest.getWorkspaceId(), taskInitializeRequest.getTeamId());
        taskCustomFieldValueValidator.validateValuesAndRequiredFieldsOfNewTask(workspaceAndTeamFieldsCombined, customFieldValues, taskInitializeRequest.getTeamId());
    }

    private void validateReminderHasItsTaskDates(TaskInitializeRequest taskInitializeRequest) {
        TaskInitializeReminderRequest reminder = taskInitializeRequest.getReminder();
        if (Objects.isNull(reminder)) {
            return;
        }
        if (Boolean.TRUE.equals(reminder.getBeforeAssignedDate()) && Objects.isNull(taskInitializeRequest.getAssignedDate())) {
            throw new BusinessException("task.init.reminder-needs-assigned-date");
        }
        if (Boolean.TRUE.equals(reminder.getBeforeDueDate()) && Objects.isNull(taskInitializeRequest.getDueDate())) {
            throw new BusinessException("task.init.reminder-needs-due-date");
        }
    }

    private void validateAllCollaboratorsHasTeamAndWorkspaceAccess(TaskInitializeRequest taskInitializeRequest) {
        String workspaceId = taskInitializeRequest.getWorkspaceId();
        String teamId = taskInitializeRequest.getTeamId();
        List<String> collaboratorIds = taskInitializeRequest.getCollaboratorIds();
        if (Objects.nonNull(collaboratorIds) && !collaboratorIds.isEmpty()) {
            workspaceValidator.validateAllHasAccess(collaboratorIds, workspaceId);
            teamAccessValidator.validateAllHasTeamAccess(collaboratorIds, teamId);
        }
    }

    private void validateAssigneeHasTeamAndWorkflowAccess(TaskInitializeRequest taskInitializeRequest) {
        String workspaceId = taskInitializeRequest.getWorkspaceId();
        String teamId = taskInitializeRequest.getTeamId();
        String assignedTo = taskInitializeRequest.getAssignedTo();
        if (StringUtils.isNotBlank(assignedTo)) {
            workspaceValidator.validateHasAccess(assignedTo, workspaceId);
            teamAccessValidator.validateTeamAccess(assignedTo, teamId);
        }
    }

    private void validateProjectAndMilestoneId(TaskInitializeRequest taskInitializeRequest, String currentAccount) {
        if (StringHelper.isNotEmpty(taskInitializeRequest.getProjectId())) {
            projectAccessValidator.validateHasExplicitAccess(taskInitializeRequest.getProjectId(), currentAccount);
            projectAccessValidator.validateProjectAndWorkspaceIsInSameWorkspace(taskInitializeRequest.getProjectId(), taskInitializeRequest.getWorkspaceId());
            if (StringHelper.isNotEmpty(taskInitializeRequest.getMilestoneId())) {
                milestoneValidator.validateMilestoneIsInProject(taskInitializeRequest.getProjectId(), taskInitializeRequest.getMilestoneId());
            }
        }
    }

    private void validateTopicAndNewTaskIsInSameTeamAndWorkspace(TaskInitializeRequest taskInitializeRequest) {
        String topicId = taskInitializeRequest.getTopicId();
        if (Objects.nonNull(topicId)) {
            TopicDto topicDto = topicRetrieveService.retrieve(topicId);
            if (!taskInitializeRequest.getTeamId().equalsIgnoreCase(topicDto.getTeamId()) || !taskInitializeRequest.getWorkspaceId().equalsIgnoreCase(topicDto.getWorkspaceId())) {
                throw new NotValidException();
            }
        }
    }

    private void validateSubtaskAndNewTaskIsInSameTeamAndWorkspace(TaskInitializeRequest taskInitializeRequest) {
        String subTaskOf = taskInitializeRequest.getSubTaskOf();
        if (Objects.nonNull(subTaskOf)) {
            TaskDto taskDto = taskRetrieveService.retrievePlain(subTaskOf);
            if (!taskInitializeRequest.getTeamId().equalsIgnoreCase(taskDto.getTeamId()) || !taskInitializeRequest.getWorkspaceId().equalsIgnoreCase(taskDto.getWorkspaceId())) {
                throw new NotValidException();
            }
        }
    }

    private void validateTaskBoardAccess(TaskInitializeRequest taskInitializeRequest, String currentAccount) {
        if (Objects.nonNull(taskInitializeRequest.getBoardId())) {
            taskBoardAccessValidator.validateHasTaskBoardAccess(taskInitializeRequest.getBoardId(), currentAccount);
        }
    }

    private void validateDueDateIsAfterAssignedDate(ZonedDateTime assignedDate, ZonedDateTime dueDate) {
        if (Objects.nonNull(assignedDate) && Objects.nonNull(dueDate) && assignedDate.isAfter(dueDate)) {
            throw new BusinessException("task.init.assigned-date-after-due-date");
        }
    }

    private void validateWorkspaceAccess(String accountId, TaskInitializeRequest taskInitializeRequest) {
        workspaceValidator.validateHasAccess(accountId, taskInitializeRequest.getWorkspaceId());
    }

    private void validateTeamAccess(String currentAccount, TaskInitializeRequest taskInitializeRequest) {
        teamAccessValidator.validateTeamAccess(currentAccount, taskInitializeRequest.getWorkspaceId(), taskInitializeRequest.getTeamId());
    }

    private void validateTeamExistenceAndState(TaskInitializeRequest taskInitializeRequest) {
        boolean existsAndActive = teamRetrieveService.checkTeamExistenceWithState(taskInitializeRequest.getWorkspaceId(), taskInitializeRequest.getTeamId(), TeamStateType.ACTIVE);
        if (Boolean.FALSE.equals(existsAndActive)) {
            throw new BusinessException();
        }
    }

    private void retrieveAndSetTeamDto(TaskDto initializedTask) {
        TeamDto teamDto = teamRetrieveService.retrieveTeam(initializedTask.getTeamId());
        initializedTask.setTeam(teamDto);
    }

    private void retrieveAndSetWorkspaceDto(TaskDto initializedTask) {
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(initializedTask.getWorkspaceId());
        initializedTask.setWorkspace(workspaceDto);
    }

    // The url was built when the new task had no team or workspace loaded, so it is built again from them.
    private void fillTaskUrl(TaskDto initializedTask) {
        String url = taskUrlConverter.taskUrl(initializedTask);
        initializedTask.setUrl(url);
    }

    private void initializeTaskBoardActivity(TaskInitializeRequest taskInitializeRequest, String currentAccount, String currentAccountSessionId, TaskDto initializedTask) {
        String boardId = taskInitializeRequest.getBoardId();
        if (Objects.nonNull(boardId)) {
            taskActivityService.initializeTaskAddedToTaskBoardActivity(currentAccount, currentAccountSessionId, initializedTask, taskInitializeRequest.getBoardId());
        }
    }

    private void initializeReminders(TaskInitializeRequest taskInitializeRequest, String currentAccount, TaskDto initializedTask) {
        TaskInitializeReminderRequest reminder = taskInitializeRequest.getReminder();
        if (Objects.isNull(reminder) || !requestsAnyReminder(reminder)) {
            return;
        }
        log.info("Initialize reminders of the new task has started. taskId: {}", initializedTask.getTaskId());
        InitializeTaskRemindersVo initializeTaskRemindersVo = reminderConverter.map(reminder, initializedTask.getTaskId(), currentAccount);
        taskReminderOperationService.initializeTaskReminders(initializeTaskRemindersVo);
    }

    private boolean requestsAnyReminder(TaskInitializeReminderRequest reminder) {
        return Boolean.TRUE.equals(reminder.getBeforeAssignedDate())
                || Boolean.TRUE.equals(reminder.getBeforeDueDate())
                || Objects.nonNull(reminder.getSpecificRemindDate());
    }

    private TaskResponse mapResponse(TaskDto taskDto) {
        TaskResponse taskResponse = new TaskResponse();
        taskResponse.setTaskDto(taskDto);
        return taskResponse;
    }
}
