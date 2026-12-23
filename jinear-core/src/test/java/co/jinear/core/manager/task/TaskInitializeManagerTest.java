package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.converter.task.TaskInitializeVoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.request.task.TaskInitializeReminderRequest;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.InitializeTaskRemindersVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.mention.TaskMentionService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.MilestoneValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskInitializeManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String OTHER_TEAM_ID = "team-2";
    private static final String TASK_ID = "task-1";
    private static final String PARENT_TASK_ID = "parent-task-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String BOARD_ID = "board-1";
    private static final String PROJECT_ID = "project-1";
    private static final String MILESTONE_ID = "milestone-1";
    private static final String ASSIGNEE_ID = "assignee-1";
    private static final String COLLABORATOR_ID = "collaborator-1";

    @Mock
    private TaskMentionService taskMentionService;
    @Mock
    private TaskInitializeService taskInitializeService;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TeamAccessValidator teamAccessValidator;
    @Mock
    private TaskInitializeVoConverter taskInitializeVoConverter;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private TaskBoardAccessValidator taskBoardAccessValidator;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private MilestoneValidator milestoneValidator;
    @Mock
    private TaskReminderOperationService taskReminderOperationService;
    @Mock
    private ReminderConverter reminderConverter;
    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    @Mock
    private TaskCustomFieldValueValidator taskCustomFieldValueValidator;
    @Mock
    private TaskCustomFieldVoConverter taskCustomFieldVoConverter;
    @Mock
    private TaskTeamVisibilityMaskService taskTeamVisibilityMaskService;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;

    private TaskInitializeManager taskInitializeManager;

    @BeforeEach
    void setUp() {
        taskInitializeManager = new TaskInitializeManager(
                taskInitializeService,
                teamRetrieveService,
                sessionInfoService,
                workspaceValidator,
                teamAccessValidator,
                taskInitializeVoConverter,
                taskActivityService,
                taskBoardAccessValidator,
                taskRetrieveService,
                topicRetrieveService,
                projectAccessValidator,
                milestoneValidator,
                taskReminderOperationService,
                reminderConverter,
                taskCustomFieldRetrieveService,
                taskCustomFieldValueValidator,
                taskCustomFieldVoConverter,
                taskTeamVisibilityMaskService,
                taskAccessValidator,
                taskMentionService
        );
    }

    @Test
    void should_initialize_task_and_return_the_task_read_again_with_hidden_relations_masked() {
        TaskInitializeRequest request = buildRequest();
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        TaskDto initializedTaskDto = buildTaskDto(TASK_ID, TEAM_ID);
        TaskDto maskedTaskDto = buildTaskDto(TASK_ID, TEAM_ID);
        givenSessionAndActiveTeam();
        when(taskInitializeVoConverter.map(request)).thenReturn(taskInitializeVo);
        when(taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo)).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(initializedTaskDto);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, initializedTaskDto)).thenReturn(maskedTaskDto);

        TaskResponse response = taskInitializeManager.initializeTask(request);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        assertThat(taskInitializeVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(taskInitializeVo.getOwnerSessionId()).isEqualTo(SESSION_ID);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, teamRetrieveService, teamAccessValidator, taskCustomFieldVoConverter,
                taskCustomFieldRetrieveService, taskCustomFieldValueValidator, taskInitializeVoConverter, taskInitializeService, taskRetrieveService,
                taskActivityService, taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(teamRetrieveService).checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE);
        inOrder.verify(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);
        inOrder.verify(taskCustomFieldVoConverter).mapAll(List.of());
        inOrder.verify(taskCustomFieldRetrieveService).retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(WORKSPACE_ID, TEAM_ID);
        inOrder.verify(taskCustomFieldValueValidator).validateValuesAndRequiredFieldsOfNewTask(List.of(), List.of(), TEAM_ID);
        inOrder.verify(taskInitializeVoConverter).map(request);
        inOrder.verify(taskInitializeService).initializeTaskAndReturnTaskId(taskInitializeVo);
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskActivityService).initializeNewTaskActivity(ACCOUNT_ID, SESSION_ID, initializedTaskDto);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, initializedTaskDto);
        inOrder.verifyNoMoreInteractions();
        verify(taskMentionService).saveAndNotifyMentionsOfNewTask(ACCOUNT_ID, SESSION_ID, initializedTaskDto);
        verifyNoInteractions(taskBoardAccessValidator, topicRetrieveService, projectAccessValidator, milestoneValidator, taskAccessValidator,
                reminderConverter, taskReminderOperationService);
    }

    @Test
    void should_validate_every_optional_part_of_request_before_initialization_and_add_board_activity_and_reminders_after_it() {
        ZonedDateTime assignedDate = ZonedDateTime.parse("2026-12-10T09:00:00Z");
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-12-12T09:00:00Z");
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setBeforeAssignedDate(true);
        reminder.setBeforeDueDate(true);
        TaskInitializeRequest request = buildRequest();
        request.setAssignedDate(assignedDate);
        request.setDueDate(dueDate);
        request.setBoardId(BOARD_ID);
        request.setSubTaskOf(PARENT_TASK_ID);
        request.setTopicId(TOPIC_ID);
        request.setProjectId(PROJECT_ID);
        request.setMilestoneId(MILESTONE_ID);
        request.setAssignedTo(ASSIGNEE_ID);
        request.setCollaboratorIds(List.of(COLLABORATOR_ID));
        request.setReminder(reminder);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, TEAM_ID);
        TopicDto topicDto = buildTopicDto(TEAM_ID, WORKSPACE_ID);
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        TaskDto initializedTaskDto = buildTaskDto(TASK_ID, TEAM_ID);
        InitializeTaskRemindersVo initializeTaskRemindersVo = new InitializeTaskRemindersVo();
        givenSessionAndActiveTeam();
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        when(taskInitializeVoConverter.map(request)).thenReturn(taskInitializeVo);
        when(taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo)).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(initializedTaskDto);
        when(reminderConverter.map(reminder, TASK_ID, ACCOUNT_ID)).thenReturn(initializeTaskRemindersVo);

        taskInitializeManager.initializeTask(request);

        InOrder inOrder = inOrder(workspaceValidator, teamAccessValidator, taskBoardAccessValidator, taskRetrieveService, taskAccessValidator,
                topicRetrieveService, projectAccessValidator, milestoneValidator, taskCustomFieldValueValidator, taskInitializeService,
                taskActivityService, reminderConverter, taskReminderOperationService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);
        inOrder.verify(taskBoardAccessValidator).validateHasTaskBoardAccess(BOARD_ID, ACCOUNT_ID);
        inOrder.verify(taskRetrieveService).retrievePlain(PARENT_TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, parentTaskDto);
        inOrder.verify(topicRetrieveService).retrieve(TOPIC_ID);
        inOrder.verify(projectAccessValidator).validateHasExplicitAccess(PROJECT_ID, ACCOUNT_ID);
        inOrder.verify(projectAccessValidator).validateProjectAndWorkspaceIsInSameWorkspace(PROJECT_ID, WORKSPACE_ID);
        inOrder.verify(milestoneValidator).validateMilestoneIsInProject(PROJECT_ID, MILESTONE_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ASSIGNEE_ID, WORKSPACE_ID);
        inOrder.verify(teamAccessValidator).validateTeamMember(ASSIGNEE_ID, TEAM_ID);
        inOrder.verify(workspaceValidator).validateAllHasAccess(List.of(COLLABORATOR_ID), WORKSPACE_ID);
        inOrder.verify(teamAccessValidator).validateAllHasTeamAccess(List.of(COLLABORATOR_ID), TEAM_ID);
        inOrder.verify(taskCustomFieldValueValidator).validateValuesAndRequiredFieldsOfNewTask(List.of(), List.of(), TEAM_ID);
        inOrder.verify(taskInitializeService).initializeTaskAndReturnTaskId(taskInitializeVo);
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskActivityService).initializeNewTaskActivity(ACCOUNT_ID, SESSION_ID, initializedTaskDto);
        inOrder.verify(taskActivityService).initializeTaskAddedToTaskBoardActivity(ACCOUNT_ID, SESSION_ID, initializedTaskDto, BOARD_ID);
        inOrder.verify(reminderConverter).map(reminder, TASK_ID, ACCOUNT_ID);
        inOrder.verify(taskReminderOperationService).initializeTaskReminders(initializeTaskRemindersVo);
        inOrder.verifyNoMoreInteractions();
        verify(teamAccessValidator, never()).validateTeamAccess(ASSIGNEE_ID, TEAM_ID);
    }

    @Test
    void should_refuse_initialization_when_account_is_not_in_workspace() {
        TaskInitializeRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(teamRetrieveService, teamAccessValidator, taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_team_is_not_active() {
        TaskInitializeRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamRetrieveService.checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE)).thenReturn(false);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamAccessValidator, taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_account_has_no_team_access() {
        TaskInitializeRequest request = buildRequest();
        givenSessionAndActiveTeam();
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_assigned_date_is_after_due_date() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedDate(ZonedDateTime.parse("2026-12-12T09:00:00Z"));
        request.setDueDate(ZonedDateTime.parse("2026-12-10T09:00:00Z"));
        givenSessionAndActiveTeam();

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.init.assigned-date-after-due-date");

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_account_has_no_board_access() {
        TaskInitializeRequest request = buildRequest();
        request.setBoardId(BOARD_ID);
        givenSessionAndActiveTeam();
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardAccess(BOARD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_subtask_initialization_when_parent_task_is_in_another_team() {
        TaskInitializeRequest request = buildRequest();
        request.setSubTaskOf(PARENT_TASK_ID);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, OTHER_TEAM_ID);
        givenSessionAndActiveTeam();
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskAccessValidator, taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_subtask_initialization_when_parent_task_is_in_another_workspace() {
        TaskInitializeRequest request = buildRequest();
        request.setSubTaskOf(PARENT_TASK_ID);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, TEAM_ID);
        parentTaskDto.setWorkspaceId("workspace-2");
        givenSessionAndActiveTeam();
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskAccessValidator, taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_subtask_initialization_before_anything_is_written_when_parent_task_is_hidden_from_account() {
        TaskInitializeRequest request = buildRequest();
        request.setSubTaskOf(PARENT_TASK_ID);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, TEAM_ID);
        givenSessionAndActiveTeam();
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, parentTaskDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_initialize_subtask_when_parent_task_is_visible_to_account() {
        TaskInitializeRequest request = buildRequest();
        request.setSubTaskOf(PARENT_TASK_ID);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, TEAM_ID);
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, taskInitializeVo);
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);

        taskInitializeManager.initializeTask(request);

        verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, parentTaskDto);
        verify(taskInitializeService).initializeTaskAndReturnTaskId(taskInitializeVo);
    }

    @Test
    void should_refuse_initialization_when_topic_is_in_another_team() {
        TaskInitializeRequest request = buildRequest();
        request.setTopicId(TOPIC_ID);
        TopicDto topicDto = buildTopicDto(OTHER_TEAM_ID, WORKSPACE_ID);
        givenSessionAndActiveTeam();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_initialization_when_topic_is_in_another_workspace() {
        TaskInitializeRequest request = buildRequest();
        request.setTopicId(TOPIC_ID);
        TopicDto topicDto = buildTopicDto(TEAM_ID, "workspace-2");
        givenSessionAndActiveTeam();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_skip_milestone_validation_when_project_is_missing() {
        TaskInitializeRequest request = buildRequest();
        request.setMilestoneId(MILESTONE_ID);
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verifyNoInteractions(projectAccessValidator, milestoneValidator);
    }

    @Test
    void should_refuse_initialization_when_project_is_in_another_workspace() {
        TaskInitializeRequest request = buildRequest();
        request.setProjectId(PROJECT_ID);
        givenSessionAndActiveTeam();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAndWorkspaceIsInSameWorkspace(PROJECT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(milestoneValidator, taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_initialization_before_anything_is_written_when_assignee_is_not_team_member() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedTo(ASSIGNEE_ID);
        givenSessionAndActiveTeam();
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamMember(ASSIGNEE_ID, TEAM_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_validate_assignee_as_workspace_member_and_team_member_without_team_access_check() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedTo(ASSIGNEE_ID);
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verify(workspaceValidator).validateHasAccess(ASSIGNEE_ID, WORKSPACE_ID);
        verify(teamAccessValidator).validateTeamMember(ASSIGNEE_ID, TEAM_ID);
        verify(teamAccessValidator, never()).validateTeamAccess(ASSIGNEE_ID, TEAM_ID);
    }

    @Test
    void should_skip_assignee_validation_when_assignee_is_blank() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedTo(" ");
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verify(workspaceValidator, never()).validateHasAccess(" ", WORKSPACE_ID);
        verify(teamAccessValidator, never()).validateTeamMember(any(), any());
    }

    @Test
    void should_refuse_initialization_when_a_collaborator_has_no_team_access() {
        TaskInitializeRequest request = buildRequest();
        request.setCollaboratorIds(List.of(COLLABORATOR_ID));
        givenSessionAndActiveTeam();
        doThrow(new NoAccessException()).when(teamAccessValidator).validateAllHasTeamAccess(List.of(COLLABORATOR_ID), TEAM_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_skip_collaborator_validation_when_collaborator_list_is_empty() {
        TaskInitializeRequest request = buildRequest();
        request.setCollaboratorIds(List.of());
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verify(workspaceValidator, never()).validateAllHasAccess(any(), any());
        verify(teamAccessValidator, never()).validateAllHasTeamAccess(any(), any());
    }

    @Test
    void should_refuse_initialization_before_anything_is_written_when_assigned_date_reminder_has_no_assigned_date() {
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setBeforeAssignedDate(true);
        TaskInitializeRequest request = buildRequest();
        request.setReminder(reminder);
        givenSessionAndActiveTeam();

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.init.reminder-needs-assigned-date");

        verifyNoInteractions(taskInitializeService, taskReminderOperationService);
    }

    @Test
    void should_refuse_initialization_before_anything_is_written_when_due_date_reminder_has_no_due_date() {
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setBeforeDueDate(true);
        TaskInitializeRequest request = buildRequest();
        request.setReminder(reminder);
        givenSessionAndActiveTeam();

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.init.reminder-needs-due-date");

        verifyNoInteractions(taskInitializeService, taskReminderOperationService);
    }

    @Test
    void should_initialize_no_reminder_when_reminder_requests_nothing() {
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setBeforeAssignedDate(false);
        reminder.setSpecificRemindDateRepeatType(RepeatType.NONE);
        TaskInitializeRequest request = buildRequest();
        request.setReminder(reminder);
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verifyNoInteractions(reminderConverter, taskReminderOperationService);
    }

    @Test
    void should_initialize_reminders_of_new_task_from_reminder_request() {
        ZonedDateTime remindAt = ZonedDateTime.now().plusDays(1);
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setBeforeDueDate(true);
        reminder.setSpecificRemindDate(remindAt);
        reminder.setSpecificRemindDateRepeatType(RepeatType.DAILY);
        TaskInitializeRequest request = buildRequest();
        request.setDueDate(ZonedDateTime.now().plusDays(2));
        request.setReminder(reminder);
        InitializeTaskRemindersVo initializeTaskRemindersVo = new InitializeTaskRemindersVo();
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, new TaskInitializeVo());
        when(reminderConverter.map(reminder, TASK_ID, ACCOUNT_ID)).thenReturn(initializeTaskRemindersVo);

        taskInitializeManager.initializeTask(request);

        verify(taskReminderOperationService).initializeTaskReminders(initializeTaskRemindersVo);
    }

    @Test
    void should_initialize_reminders_when_only_a_specific_remind_date_is_requested() {
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setSpecificRemindDate(ZonedDateTime.now().plusDays(1));
        TaskInitializeRequest request = buildRequest();
        request.setReminder(reminder);
        InitializeTaskRemindersVo initializeTaskRemindersVo = new InitializeTaskRemindersVo();
        givenSessionAndActiveTeam();
        givenTaskIsInitialized(request, new TaskInitializeVo());
        when(reminderConverter.map(reminder, TASK_ID, ACCOUNT_ID)).thenReturn(initializeTaskRemindersVo);

        taskInitializeManager.initializeTask(request);

        verify(taskReminderOperationService).initializeTaskReminders(initializeTaskRemindersVo);
    }

    private void givenSessionAndActiveTeam() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamRetrieveService.checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE)).thenReturn(true);
    }

    private void givenTaskIsInitialized(TaskInitializeRequest request, TaskInitializeVo taskInitializeVo) {
        TaskDto initializedTaskDto = buildTaskDto(TASK_ID, TEAM_ID);
        when(taskInitializeVoConverter.map(request)).thenReturn(taskInitializeVo);
        when(taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo)).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(initializedTaskDto);
    }

    private TaskInitializeRequest buildRequest() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTeamId(TEAM_ID);
        request.setTitle("Release");
        return request;
    }

    private TaskDto buildTaskDto(String taskId, String teamId) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(taskId);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setTeamId(teamId);
        return taskDto;
    }

    private TopicDto buildTopicDto(String teamId, String workspaceId) {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId(TOPIC_ID);
        topicDto.setTeamId(teamId);
        topicDto.setWorkspaceId(workspaceId);
        return topicDto;
    }

    @Test
    void should_throw_exception_when_new_task_lacks_value_of_required_custom_field() {
        TaskInitializeManager managerWithRealCustomFieldCollaborators = managerWithRealCustomFieldCollaborators();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamRetrieveService.checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE)).thenReturn(true);
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(WORKSPACE_ID, TEAM_ID)).thenReturn(List.of(
                customField("client", "Client", true),
                customField("notes", "Notes", false)));
        TaskInitializeRequest request = requestWithCustomFieldValues(customFieldText("notes", "later"));

        assertThatThrownBy(() -> managerWithRealCustomFieldCollaborators.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.required-missing");

        verifyNoInteractions(taskInitializeService);
    }

    @Test
    void should_give_custom_field_values_to_new_task() {
        TaskInitializeManager managerWithRealCustomFieldCollaborators = managerWithRealCustomFieldCollaborators();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamRetrieveService.checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE)).thenReturn(true);
        when(taskInitializeService.initializeTaskAndReturnTaskId(any(TaskInitializeVo.class))).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(buildTaskDto(TASK_ID, TEAM_ID));
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(WORKSPACE_ID, TEAM_ID)).thenReturn(List.of(
                customField("client", "Client", true),
                customField("notes", "Notes", false)));
        TaskInitializeRequest request = requestWithCustomFieldValues(customFieldText("client", "Acme"), customFieldText("notes", "later"));

        managerWithRealCustomFieldCollaborators.initializeTask(request);

        ArgumentCaptor<TaskInitializeVo> taskInitializeVoCaptor = ArgumentCaptor.forClass(TaskInitializeVo.class);
        verify(taskInitializeService).initializeTaskAndReturnTaskId(taskInitializeVoCaptor.capture());
        assertThat(taskInitializeVoCaptor.getValue().getCustomFieldValues())
                .extracting(TaskCustomFieldValueVo::getTaskCustomFieldId, TaskCustomFieldValueVo::getTextValue)
                .containsExactly(
                        tuple("client", "Acme"),
                        tuple("notes", "later"));
    }

    private TaskInitializeManager managerWithRealCustomFieldCollaborators() {
        return new TaskInitializeManager(
                taskInitializeService,
                teamRetrieveService,
                sessionInfoService,
                workspaceValidator,
                teamAccessValidator,
                Mappers.getMapper(TaskInitializeVoConverter.class),
                taskActivityService,
                taskBoardAccessValidator,
                taskRetrieveService,
                topicRetrieveService,
                projectAccessValidator,
                milestoneValidator,
                taskReminderOperationService,
                reminderConverter,
                taskCustomFieldRetrieveService,
                new TaskCustomFieldValueValidator(teamMemberRetrieveService),
                Mappers.getMapper(TaskCustomFieldVoConverter.class),
                taskTeamVisibilityMaskService,
                taskAccessValidator,
                taskMentionService
        );
    }

    private TaskCustomFieldDto customField(String fieldId, String name, boolean required) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setWorkspaceId(WORKSPACE_ID);
        field.setName(name);
        field.setFieldType(TaskCustomFieldType.TEXT);
        field.setRequired(required);
        field.setActiveOptions(List.of());
        return field;
    }

    private TaskInitializeCustomFieldValueRequest customFieldText(String fieldId, String text) {
        TaskInitializeCustomFieldValueRequest value = new TaskInitializeCustomFieldValueRequest();
        value.setTaskCustomFieldId(fieldId);
        value.setTextValue(text);
        return value;
    }

    private TaskInitializeRequest requestWithCustomFieldValues(TaskInitializeCustomFieldValueRequest... values) {
        TaskInitializeRequest request = buildRequest();
        request.setCustomFieldValues(List.of(values));
        return request;
    }
}
