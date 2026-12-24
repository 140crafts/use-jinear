package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDatesUpdateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.project.MilestoneDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.ProjectTeamDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.task.TaskAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskCollaboratorUpdateRequest;
import co.jinear.core.model.request.task.TaskDateUpdateRequest;
import co.jinear.core.model.request.task.TaskProjectAndMilestoneUpdateRequest;
import co.jinear.core.model.request.task.TaskUpdateDescriptionRequest;
import co.jinear.core.model.request.task.TaskUpdateTitleRequest;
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
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskUpdateManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String NEW_ASSIGNEE_ID = "assignee-1";
    private static final String COLLABORATOR_ID = "collaborator-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TASK_ID = "task-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String WORKFLOW_STATUS_ID = "status-1";
    private static final String REMINDERS_PASSIVE_ID = "passive-1";
    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";
    private static final String MILESTONE_ID = "milestone-1";
    private static final String TIME_ZONE = "Europe/Istanbul";

    @Mock
    private TaskMentionService taskMentionService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TeamAccessValidator teamAccessValidator;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskUpdateService taskUpdateService;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private TaskDatesUpdateVoConverter taskDatesUpdateVoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private MilestoneRetrieveService milestoneRetrieveService;
    @Mock
    private TaskCollaboratorService taskCollaboratorService;
    @Mock
    private TaskTeamVisibilityMaskService taskTeamVisibilityMaskService;
    @Mock
    private TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;

    private TaskUpdateManager taskUpdateManager;

    @BeforeEach
    void setUp() {
        taskUpdateManager = new TaskUpdateManager(
                sessionInfoService,
                workspaceValidator,
                teamAccessValidator,
                taskAccessValidator,
                taskRetrieveService,
                taskUpdateService,
                taskActivityService,
                topicRetrieveService,
                taskDatesUpdateVoConverter,
                accountRetrieveService,
                passiveService,
                projectRetrieveService,
                milestoneRetrieveService,
                taskCollaboratorService,
                taskTeamVisibilityMaskService,
                teamWorkflowStatusRetrieveService,
                taskMentionService
        );
    }

    @Test
    void should_update_task_title_and_initialize_title_activity() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("New title");
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(taskUpdateService.updateTaskTitle(any(TaskTitleUpdateVo.class))).thenReturn(taskDtoAfterUpdate);

        taskUpdateManager.updateTaskTitle(TASK_ID, request);

        ArgumentCaptor<TaskTitleUpdateVo> taskTitleUpdateVoCaptor = ArgumentCaptor.forClass(TaskTitleUpdateVo.class);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, taskUpdateService, taskActivityService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        inOrder.verify(taskUpdateService).updateTaskTitle(taskTitleUpdateVoCaptor.capture());
        inOrder.verify(taskActivityService).initializeEditTitleActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
        TaskTitleUpdateVo taskTitleUpdateVo = taskTitleUpdateVoCaptor.getValue();
        assertThat(taskTitleUpdateVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskTitleUpdateVo.getTitle()).isEqualTo("New title");
    }

    @Test
    void should_refuse_title_update_when_account_has_no_task_access() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("New title");
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskTitle(TASK_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskUpdateService, taskActivityService);
    }

    @Test
    void should_update_task_description_and_initialize_description_activity() {
        TaskUpdateDescriptionRequest request = new TaskUpdateDescriptionRequest();
        request.setDescription("<p>Steps</p>");
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(taskUpdateService.updateTaskDescription(any(TaskDescriptionUpdateVo.class))).thenReturn(taskDtoAfterUpdate);

        taskUpdateManager.updateTaskDescription(TASK_ID, request);

        ArgumentCaptor<TaskDescriptionUpdateVo> taskDescriptionUpdateVoCaptor = ArgumentCaptor.forClass(TaskDescriptionUpdateVo.class);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, taskUpdateService, taskActivityService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        inOrder.verify(taskUpdateService).updateTaskDescription(taskDescriptionUpdateVoCaptor.capture());
        inOrder.verify(taskActivityService).initializeEditDescriptionActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        verify(taskMentionService).saveAndNotifyMentionsAddedToDescription(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
        TaskDescriptionUpdateVo taskDescriptionUpdateVo = taskDescriptionUpdateVoCaptor.getValue();
        assertThat(taskDescriptionUpdateVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskDescriptionUpdateVo.getDescription()).isEqualTo("<p>Steps</p>");
    }

    @Test
    void should_refuse_description_update_when_account_has_no_task_access() {
        TaskUpdateDescriptionRequest request = new TaskUpdateDescriptionRequest();
        request.setDescription("<p>Steps</p>");
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskDescription(TASK_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskUpdateService, taskActivityService);
    }

    @Test
    void should_update_workflow_status_and_give_cancelled_reminders_to_account() {
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        UpdateTaskWorkflowDto updateTaskWorkflowDto = new UpdateTaskWorkflowDto();
        updateTaskWorkflowDto.setTaskDto(taskDtoAfterUpdate);
        updateTaskWorkflowDto.setRemindersPassiveId(REMINDERS_PASSIVE_ID);
        givenSessionAndTask(taskDtoBeforeUpdate);
        givenWorkflowStatusOfTeam(TEAM_ID);
        when(taskUpdateService.updateTaskWorkflow(TASK_ID, WORKFLOW_STATUS_ID)).thenReturn(updateTaskWorkflowDto);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate)).thenReturn(maskedTaskDto);

        TaskResponse response = taskUpdateManager.updateTaskWorkflowStatus(TASK_ID, WORKFLOW_STATUS_ID);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, teamWorkflowStatusRetrieveService, taskUpdateService, taskActivityService,
                passiveService, taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        inOrder.verify(teamWorkflowStatusRetrieveService).retrieve(WORKFLOW_STATUS_ID);
        inOrder.verify(taskUpdateService).updateTaskWorkflow(TASK_ID, WORKFLOW_STATUS_ID);
        inOrder.verify(taskActivityService).initializeStatusUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verify(passiveService).assignOwnership(REMINDERS_PASSIVE_ID, ACCOUNT_ID);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_answer_workflow_status_update_with_hidden_relations_masked_and_assign_no_passive_when_no_reminder_was_cancelled() {
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        UpdateTaskWorkflowDto updateTaskWorkflowDto = new UpdateTaskWorkflowDto();
        updateTaskWorkflowDto.setTaskDto(taskDtoAfterUpdate);
        givenSessionAndTask(taskDtoBeforeUpdate);
        givenWorkflowStatusOfTeam(TEAM_ID);
        when(taskUpdateService.updateTaskWorkflow(TASK_ID, WORKFLOW_STATUS_ID)).thenReturn(updateTaskWorkflowDto);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate)).thenReturn(maskedTaskDto);

        TaskResponse response = taskUpdateManager.updateTaskWorkflowStatus(TASK_ID, WORKFLOW_STATUS_ID);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_refuse_workflow_status_update_when_status_is_in_another_team() {
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        givenWorkflowStatusOfTeam("team-2");

        assertThatThrownBy(() -> taskUpdateManager.updateTaskWorkflowStatus(TASK_ID, WORKFLOW_STATUS_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.workflow-status.not-in-task-team");

        verifyNoInteractions(taskUpdateService, taskActivityService, passiveService);
    }

    @Test
    void should_refuse_workflow_status_update_when_account_has_no_task_access() {
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskWorkflowStatus(TASK_ID, WORKFLOW_STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusRetrieveService, taskUpdateService, taskActivityService, passiveService);
    }

    @Test
    void should_update_task_topic_when_topic_is_in_task_team() {
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        TopicDto topicDto = buildTopicDto("TEAM-1");
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(topicRetrieveService.retrieveOptional(TOPIC_ID)).thenReturn(Optional.of(topicDto));
        when(taskUpdateService.updateTaskTopic(TASK_ID, TOPIC_ID)).thenReturn(taskDtoAfterUpdate);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate)).thenReturn(maskedTaskDto);

        TaskResponse response = taskUpdateManager.updateTaskTopic(TASK_ID, TOPIC_ID);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, topicRetrieveService, taskUpdateService, taskActivityService,
                taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        inOrder.verify(topicRetrieveService).retrieveOptional(TOPIC_ID);
        inOrder.verify(taskUpdateService).updateTaskTopic(TASK_ID, TOPIC_ID);
        inOrder.verify(taskActivityService).initializeTopicUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_task_topic_update_when_topic_is_in_another_team() {
        TaskDto taskDto = buildTaskDto();
        TopicDto topicDto = buildTopicDto("team-2");
        givenSessionAndTask(taskDto);
        when(topicRetrieveService.retrieveOptional(TOPIC_ID)).thenReturn(Optional.of(topicDto));

        assertThatThrownBy(() -> taskUpdateManager.updateTaskTopic(TASK_ID, TOPIC_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskUpdateService, taskActivityService);
    }

    @Test
    void should_refuse_task_topic_update_when_topic_does_not_exist() {
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        when(topicRetrieveService.retrieveOptional(TOPIC_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskUpdateManager.updateTaskTopic(TASK_ID, TOPIC_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskUpdateService, taskActivityService);
    }

    @Test
    void should_refuse_task_topic_update_when_account_has_no_task_access() {
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskTopic(TASK_ID, TOPIC_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(topicRetrieveService, taskUpdateService, taskActivityService);
    }

    @Test
    void should_remove_task_topic_without_topic_check() {
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(taskUpdateService.updateTaskTopic(TASK_ID, null)).thenReturn(taskDtoAfterUpdate);

        taskUpdateManager.removeTaskTopic(TASK_ID);

        verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        verify(taskUpdateService).updateTaskTopic(TASK_ID, null);
        verify(taskActivityService).initializeTopicUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        verifyNoInteractions(topicRetrieveService);
    }

    @Test
    void should_update_task_dates_and_initialize_dates_activity() {
        TaskDateUpdateRequest request = buildDateUpdateRequest("2026-12-14T08:00:00Z", "2026-12-18T08:00:00Z", true);
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        PlainAccountProfileDto accountProfileDto = buildAccountProfileDto();
        TaskDatesUpdateVo taskDatesUpdateVo = new TaskDatesUpdateVo();
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID)).thenReturn(accountProfileDto);
        when(taskDatesUpdateVoConverter.map(request, TASK_ID)).thenReturn(taskDatesUpdateVo);
        when(taskUpdateService.updateTaskDates(taskDatesUpdateVo)).thenReturn(taskDtoAfterUpdate);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate)).thenReturn(maskedTaskDto);

        TaskResponse response = taskUpdateManager.updateTaskDates(TASK_ID, request);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, accountRetrieveService, taskDatesUpdateVoConverter,
                taskUpdateService, taskActivityService, taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        inOrder.verify(accountRetrieveService).retrievePlainAccountProfile(ACCOUNT_ID);
        inOrder.verify(taskDatesUpdateVoConverter).map(request, TASK_ID);
        inOrder.verify(taskUpdateService).updateTaskDates(taskDatesUpdateVo);
        inOrder.verify(taskActivityService).initializeDatesUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_dates_update_when_assigned_date_is_after_due_date_on_another_day_of_account_time_zone() {
        TaskDateUpdateRequest request = buildDateUpdateRequest("2026-12-14T22:00:00Z", "2026-12-14T10:00:00Z", false);
        TaskDto taskDto = buildTaskDto();
        PlainAccountProfileDto accountProfileDto = buildAccountProfileDto();
        givenSessionAndTask(taskDto);
        when(accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID)).thenReturn(accountProfileDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskDates(TASK_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.reminder.due-date-not-future");

        verifyNoInteractions(taskDatesUpdateVoConverter, taskUpdateService, taskActivityService);
    }

    @Test
    void should_refuse_dates_update_when_assigned_date_is_after_precise_due_date_on_the_same_day() {
        TaskDateUpdateRequest request = buildDateUpdateRequest("2026-12-14T15:00:00Z", "2026-12-14T10:00:00Z", true);
        TaskDto taskDto = buildTaskDto();
        PlainAccountProfileDto accountProfileDto = buildAccountProfileDto();
        givenSessionAndTask(taskDto);
        when(accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID)).thenReturn(accountProfileDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskDates(TASK_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.reminder.due-date-not-future");

        verifyNoInteractions(taskUpdateService);
    }

    @Test
    void should_update_task_dates_when_assigned_date_is_after_not_precise_due_date_on_the_same_day_of_account_time_zone() {
        TaskDateUpdateRequest request = buildDateUpdateRequest("2026-12-14T20:00:00Z", "2026-12-14T10:00:00Z", false);
        TaskDto taskDto = buildTaskDto();
        PlainAccountProfileDto accountProfileDto = buildAccountProfileDto();
        TaskDatesUpdateVo taskDatesUpdateVo = new TaskDatesUpdateVo();
        givenSessionAndTask(taskDto);
        when(accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID)).thenReturn(accountProfileDto);
        when(taskDatesUpdateVoConverter.map(request, TASK_ID)).thenReturn(taskDatesUpdateVo);

        taskUpdateManager.updateTaskDates(TASK_ID, request);

        verify(taskUpdateService).updateTaskDates(taskDatesUpdateVo);
    }

    @Test
    void should_update_task_dates_without_order_check_when_due_date_is_missing() {
        TaskDateUpdateRequest request = new TaskDateUpdateRequest();
        request.setAssignedDate(ZonedDateTime.parse("2026-12-14T20:00:00Z"));
        TaskDto taskDto = buildTaskDto();
        PlainAccountProfileDto accountProfileDto = buildAccountProfileDto();
        TaskDatesUpdateVo taskDatesUpdateVo = new TaskDatesUpdateVo();
        givenSessionAndTask(taskDto);
        when(accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID)).thenReturn(accountProfileDto);
        when(taskDatesUpdateVoConverter.map(request, TASK_ID)).thenReturn(taskDatesUpdateVo);

        taskUpdateManager.updateTaskDates(TASK_ID, request);

        verify(taskUpdateService).updateTaskDates(taskDatesUpdateVo);
    }

    @Test
    void should_update_task_assignee_after_new_assignee_is_validated_as_workspace_and_team_member() {
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        request.setAssigneeId(NEW_ASSIGNEE_ID);
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        TaskAssigneeUpdateVo taskAssigneeUpdateVo = new TaskAssigneeUpdateVo();
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(taskDatesUpdateVoConverter.map(request, TASK_ID)).thenReturn(taskAssigneeUpdateVo);
        when(taskUpdateService.updateTaskAssignee(taskAssigneeUpdateVo)).thenReturn(taskDtoAfterUpdate);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate)).thenReturn(maskedTaskDto);

        TaskResponse response = taskUpdateManager.updateTaskAssignee(TASK_ID, request);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, workspaceValidator, teamAccessValidator,
                taskDatesUpdateVoConverter, taskUpdateService, taskActivityService, taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        inOrder.verify(workspaceValidator).validateHasAccess(NEW_ASSIGNEE_ID, WORKSPACE_ID);
        inOrder.verify(teamAccessValidator).validateTeamMember(NEW_ASSIGNEE_ID, TEAM_ID);
        inOrder.verify(taskDatesUpdateVoConverter).map(request, TASK_ID);
        inOrder.verify(taskUpdateService).updateTaskAssignee(taskAssigneeUpdateVo);
        inOrder.verify(taskActivityService).initializeAssigneeUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
        verify(taskAccessValidator, never()).validateTaskAccess(eq(NEW_ASSIGNEE_ID), any(TaskDto.class));
    }

    @Test
    void should_refuse_assignee_update_before_the_update_when_new_assignee_is_not_team_member() {
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        request.setAssigneeId(NEW_ASSIGNEE_ID);
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamMember(NEW_ASSIGNEE_ID, TEAM_ID);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskAssignee(TASK_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskDatesUpdateVoConverter, taskUpdateService, taskActivityService);
    }

    @Test
    void should_unassign_task_without_assignee_validation_when_assignee_is_missing() {
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        TaskDto taskDto = buildTaskDto();
        TaskAssigneeUpdateVo taskAssigneeUpdateVo = new TaskAssigneeUpdateVo();
        givenSessionAndTask(taskDto);
        when(taskDatesUpdateVoConverter.map(request, TASK_ID)).thenReturn(taskAssigneeUpdateVo);

        taskUpdateManager.updateTaskAssignee(TASK_ID, request);

        verify(taskUpdateService).updateTaskAssignee(taskAssigneeUpdateVo);
        verifyNoInteractions(workspaceValidator, teamAccessValidator);
    }

    @Test
    void should_update_task_collaborators_after_all_collaborators_are_validated() {
        TaskCollaboratorUpdateRequest request = new TaskCollaboratorUpdateRequest();
        request.setCollaboratorIds(List.of(COLLABORATOR_ID));
        TaskDto taskDtoForAccessCheck = buildTaskDto();
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDtoForAccessCheck, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate)).thenReturn(maskedTaskDto);

        TaskResponse response = taskUpdateManager.updateTaskCollaborators(TASK_ID, request);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, workspaceValidator, teamAccessValidator,
                taskCollaboratorService, taskActivityService, taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoForAccessCheck);
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(workspaceValidator).validateAllHasAccess(List.of(COLLABORATOR_ID), WORKSPACE_ID);
        inOrder.verify(teamAccessValidator).validateAllHasTeamAccess(List.of(COLLABORATOR_ID), TEAM_ID);
        inOrder.verify(taskCollaboratorService).upsertTaskCollaborators(TASK_ID, List.of(COLLABORATOR_ID));
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskActivityService).initializeCollaboratorUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_collaborators_update_when_a_collaborator_is_not_in_workspace() {
        TaskCollaboratorUpdateRequest request = new TaskCollaboratorUpdateRequest();
        request.setCollaboratorIds(List.of(COLLABORATOR_ID));
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);
        doThrow(new NoAccessException()).when(workspaceValidator).validateAllHasAccess(List.of(COLLABORATOR_ID), WORKSPACE_ID);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskCollaborators(TASK_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCollaboratorService, taskActivityService);
    }

    @Test
    void should_remove_all_collaborators_without_collaborator_validation_when_list_is_empty() {
        TaskCollaboratorUpdateRequest request = new TaskCollaboratorUpdateRequest();
        request.setCollaboratorIds(List.of());
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);

        taskUpdateManager.updateTaskCollaborators(TASK_ID, request);

        verify(taskCollaboratorService).upsertTaskCollaborators(TASK_ID, List.of());
        verifyNoInteractions(workspaceValidator, teamAccessValidator);
    }

    @Test
    void should_update_task_project_and_milestone_and_initialize_both_activities() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest(PROJECT_ID, MILESTONE_ID);
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        taskDtoAfterUpdate.setProjectId(PROJECT_ID);
        taskDtoAfterUpdate.setMilestoneId(MILESTONE_ID);
        TaskDto maskedTaskDto = buildTaskDto();
        MilestoneDto milestoneDto = buildMilestoneDto(PROJECT_ID);
        ProjectDto projectDto = buildProjectDto(WORKSPACE_ID, TEAM_ID);
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(milestoneRetrieveService.retrieve(MILESTONE_ID)).thenReturn(milestoneDto);
        when(projectRetrieveService.retrieve(PROJECT_ID)).thenReturn(projectDto);
        when(taskUpdateService.updateTaskProjectAndMilestone(TASK_ID, PROJECT_ID, MILESTONE_ID)).thenReturn(taskDtoAfterUpdate);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate)).thenReturn(maskedTaskDto);

        TaskResponse response = taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, milestoneRetrieveService, projectRetrieveService,
                taskUpdateService, taskActivityService, taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDtoBeforeUpdate);
        inOrder.verify(milestoneRetrieveService).retrieve(MILESTONE_ID);
        inOrder.verify(projectRetrieveService).retrieve(PROJECT_ID);
        inOrder.verify(taskUpdateService).updateTaskProjectAndMilestone(TASK_ID, PROJECT_ID, MILESTONE_ID);
        inOrder.verify(taskActivityService).initializeTaskProjectAssignmentUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verify(taskActivityService).initializeTaskMilestoneAssignmentUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDtoAfterUpdate);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_initialize_only_project_activity_when_only_project_changes() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest(PROJECT_ID, null);
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        taskDtoAfterUpdate.setProjectId(PROJECT_ID);
        ProjectDto projectDto = buildProjectDto(WORKSPACE_ID, TEAM_ID);
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(projectRetrieveService.retrieve(PROJECT_ID)).thenReturn(projectDto);
        when(taskUpdateService.updateTaskProjectAndMilestone(TASK_ID, PROJECT_ID, null)).thenReturn(taskDtoAfterUpdate);

        taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request);

        verify(taskActivityService).initializeTaskProjectAssignmentUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        verify(taskActivityService, never()).initializeTaskMilestoneAssignmentUpdateActivity(any(), any(), any(), any());
        verifyNoInteractions(milestoneRetrieveService);
    }

    @Test
    void should_remove_task_project_without_project_checks() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest(null, null);
        TaskDto taskDtoBeforeUpdate = buildTaskDto();
        taskDtoBeforeUpdate.setProjectId(PROJECT_ID);
        TaskDto taskDtoAfterUpdate = buildTaskDto();
        givenSessionAndTask(taskDtoBeforeUpdate);
        when(taskUpdateService.updateTaskProjectAndMilestone(TASK_ID, null, null)).thenReturn(taskDtoAfterUpdate);

        taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request);

        verify(taskActivityService).initializeTaskProjectAssignmentUpdateActivity(ACCOUNT_ID, SESSION_ID, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        verifyNoInteractions(projectRetrieveService, milestoneRetrieveService);
    }

    @Test
    void should_refuse_project_and_milestone_update_when_nothing_changes() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest("PROJECT-1", MILESTONE_ID);
        TaskDto taskDto = buildTaskDto();
        taskDto.setProjectId(PROJECT_ID);
        taskDto.setMilestoneId(MILESTONE_ID);
        givenSessionAndTask(taskDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(milestoneRetrieveService, projectRetrieveService, taskUpdateService, taskActivityService);
    }

    @Test
    void should_refuse_milestone_update_when_project_is_missing() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest(null, MILESTONE_ID);
        TaskDto taskDto = buildTaskDto();
        givenSessionAndTask(taskDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(milestoneRetrieveService, projectRetrieveService, taskUpdateService);
    }

    @Test
    void should_refuse_milestone_update_when_milestone_is_in_another_project() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest(PROJECT_ID, MILESTONE_ID);
        TaskDto taskDto = buildTaskDto();
        MilestoneDto milestoneDto = buildMilestoneDto(OTHER_PROJECT_ID);
        givenSessionAndTask(taskDto);
        when(milestoneRetrieveService.retrieve(MILESTONE_ID)).thenReturn(milestoneDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectRetrieveService, taskUpdateService);
    }

    @Test
    void should_refuse_project_update_when_project_is_in_another_workspace() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest(PROJECT_ID, null);
        TaskDto taskDto = buildTaskDto();
        ProjectDto projectDto = buildProjectDto("workspace-2", TEAM_ID);
        givenSessionAndTask(taskDto);
        when(projectRetrieveService.retrieve(PROJECT_ID)).thenReturn(projectDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskUpdateService, taskActivityService);
    }

    @Test
    void should_refuse_project_update_when_task_team_is_not_in_project_teams() {
        TaskProjectAndMilestoneUpdateRequest request = buildProjectAndMilestoneRequest(PROJECT_ID, null);
        TaskDto taskDto = buildTaskDto();
        ProjectDto projectDto = buildProjectDto(WORKSPACE_ID, "team-2");
        givenSessionAndTask(taskDto);
        when(projectRetrieveService.retrieve(PROJECT_ID)).thenReturn(projectDto);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskProjectAndMilestone(TASK_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("project.assign-task.task-team-not-in-project-teams");

        verifyNoInteractions(taskUpdateService, taskActivityService);
    }

    private void givenSessionAndTask(TaskDto taskDto) {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
    }

    private void givenWorkflowStatusOfTeam(String teamId) {
        TeamWorkflowStatusDto workflowStatus = new TeamWorkflowStatusDto();
        workflowStatus.setTeamWorkflowStatusId(WORKFLOW_STATUS_ID);
        workflowStatus.setTeamId(teamId);
        when(teamWorkflowStatusRetrieveService.retrieve(WORKFLOW_STATUS_ID)).thenReturn(workflowStatus);
    }

    private TaskDto buildTaskDto() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setTeamId(TEAM_ID);
        return taskDto;
    }

    private TopicDto buildTopicDto(String teamId) {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId(TOPIC_ID);
        topicDto.setTeamId(teamId);
        return topicDto;
    }

    private PlainAccountProfileDto buildAccountProfileDto() {
        PlainAccountProfileDto accountProfileDto = new PlainAccountProfileDto();
        accountProfileDto.setAccountId(ACCOUNT_ID);
        accountProfileDto.setTimeZone(TIME_ZONE);
        return accountProfileDto;
    }

    private TaskDateUpdateRequest buildDateUpdateRequest(String assignedDate, String dueDate, boolean hasPreciseDueDate) {
        TaskDateUpdateRequest request = new TaskDateUpdateRequest();
        request.setAssignedDate(ZonedDateTime.parse(assignedDate));
        request.setDueDate(ZonedDateTime.parse(dueDate));
        request.setHasPreciseDueDate(hasPreciseDueDate);
        return request;
    }

    private TaskProjectAndMilestoneUpdateRequest buildProjectAndMilestoneRequest(String projectId, String milestoneId) {
        TaskProjectAndMilestoneUpdateRequest request = new TaskProjectAndMilestoneUpdateRequest();
        request.setProjectId(projectId);
        request.setMilestoneId(milestoneId);
        return request;
    }

    private MilestoneDto buildMilestoneDto(String projectId) {
        MilestoneDto milestoneDto = new MilestoneDto();
        milestoneDto.setMilestoneId(MILESTONE_ID);
        milestoneDto.setProjectId(projectId);
        return milestoneDto;
    }

    private ProjectDto buildProjectDto(String workspaceId, String teamId) {
        ProjectTeamDto projectTeamDto = new ProjectTeamDto();
        projectTeamDto.setProjectId(PROJECT_ID);
        projectTeamDto.setTeamId(teamId);
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(workspaceId);
        projectDto.setProjectTeams(Set.of(projectTeamDto));
        return projectDto;
    }
}
