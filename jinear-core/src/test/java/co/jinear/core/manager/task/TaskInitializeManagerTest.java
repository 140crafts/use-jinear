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
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.request.task.TaskInitializeReminderRequest;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.InitializeTaskRemindersVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.mention.TaskMentionService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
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
    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";
    private static final String TASK_ID = "task-1";
    private static final String PARENT_TASK_ID = "parent-task-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String BOARD_ID = "board-1";
    private static final String ASSIGNEE_ID = "assignee-1";
    private static final String COLLABORATOR_ID = "collaborator-1";

    @Mock
    private TaskMentionService taskMentionService;
    @Mock
    private TaskInitializeService taskInitializeService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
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
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;

    private TaskInitializeManager taskInitializeManager;

    @BeforeEach
    void setUp() {
        taskInitializeManager = new TaskInitializeManager(
                taskInitializeService,
                projectRetrieveService,
                sessionInfoService,
                workspaceValidator,
                projectAccessValidator,
                taskInitializeVoConverter,
                taskActivityService,
                taskBoardAccessValidator,
                taskRetrieveService,
                topicRetrieveService,
                taskReminderOperationService,
                reminderConverter,
                taskCustomFieldRetrieveService,
                taskCustomFieldValueValidator,
                taskCustomFieldVoConverter,
                taskProjectVisibilityMaskService,
                taskAccessValidator,
                taskMentionService
        );
    }

    @Test
    void should_initialize_task_and_return_the_task_read_again_with_hidden_relations_masked() {
        TaskInitializeRequest request = buildRequest();
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        TaskDto initializedTaskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        TaskDto maskedTaskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        givenSessionAndActiveProject();
        when(taskInitializeVoConverter.map(request)).thenReturn(taskInitializeVo);
        when(taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo)).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(initializedTaskDto);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, initializedTaskDto)).thenReturn(maskedTaskDto);

        TaskResponse response = taskInitializeManager.initializeTask(request);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        assertThat(taskInitializeVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(taskInitializeVo.getOwnerSessionId()).isEqualTo(SESSION_ID);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, projectRetrieveService, projectAccessValidator, taskCustomFieldVoConverter,
                taskCustomFieldRetrieveService, taskCustomFieldValueValidator, taskInitializeVoConverter, taskInitializeService, taskRetrieveService,
                taskActivityService, taskProjectVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectRetrieveService).checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        inOrder.verify(taskCustomFieldVoConverter).mapAll(List.of());
        inOrder.verify(taskCustomFieldRetrieveService).retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID);
        inOrder.verify(taskCustomFieldValueValidator).validateValuesAndRequiredFieldsOfNewTask(List.of(), List.of(), PROJECT_ID);
        inOrder.verify(taskInitializeVoConverter).map(request);
        inOrder.verify(taskInitializeService).initializeTaskAndReturnTaskId(taskInitializeVo);
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskActivityService).initializeNewTaskActivity(ACCOUNT_ID, SESSION_ID, initializedTaskDto);
        inOrder.verify(taskProjectVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, initializedTaskDto);
        inOrder.verifyNoMoreInteractions();
        verify(taskMentionService).saveAndNotifyMentionsOfNewTask(ACCOUNT_ID, SESSION_ID, initializedTaskDto);
        verifyNoInteractions(taskBoardAccessValidator, topicRetrieveService, taskAccessValidator,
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
        request.setAssignedTo(ASSIGNEE_ID);
        request.setCollaboratorIds(List.of(COLLABORATOR_ID));
        request.setReminder(reminder);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, PROJECT_ID);
        TopicDto topicDto = buildTopicDto(PROJECT_ID, WORKSPACE_ID);
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        TaskDto initializedTaskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        InitializeTaskRemindersVo initializeTaskRemindersVo = new InitializeTaskRemindersVo();
        givenSessionAndActiveProject();
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);
        when(taskInitializeVoConverter.map(request)).thenReturn(taskInitializeVo);
        when(taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo)).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(initializedTaskDto);
        when(reminderConverter.map(reminder, TASK_ID, ACCOUNT_ID)).thenReturn(initializeTaskRemindersVo);

        taskInitializeManager.initializeTask(request);

        InOrder inOrder = inOrder(workspaceValidator, projectAccessValidator, taskBoardAccessValidator, taskRetrieveService, taskAccessValidator,
                topicRetrieveService, taskCustomFieldValueValidator, taskInitializeService,
                taskActivityService, reminderConverter, taskReminderOperationService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        inOrder.verify(taskBoardAccessValidator).validateHasTaskBoardAccess(BOARD_ID, ACCOUNT_ID);
        inOrder.verify(taskRetrieveService).retrievePlain(PARENT_TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, parentTaskDto);
        inOrder.verify(topicRetrieveService).retrieve(TOPIC_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ASSIGNEE_ID, WORKSPACE_ID);
        inOrder.verify(projectAccessValidator).validateProjectMember(ASSIGNEE_ID, PROJECT_ID);
        inOrder.verify(workspaceValidator).validateAllHasAccess(List.of(COLLABORATOR_ID), WORKSPACE_ID);
        inOrder.verify(projectAccessValidator).validateAllHasProjectAccess(List.of(COLLABORATOR_ID), PROJECT_ID);
        inOrder.verify(taskCustomFieldValueValidator).validateValuesAndRequiredFieldsOfNewTask(List.of(), List.of(), PROJECT_ID);
        inOrder.verify(taskInitializeService).initializeTaskAndReturnTaskId(taskInitializeVo);
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(taskActivityService).initializeNewTaskActivity(ACCOUNT_ID, SESSION_ID, initializedTaskDto);
        inOrder.verify(taskActivityService).initializeTaskAddedToTaskBoardActivity(ACCOUNT_ID, SESSION_ID, initializedTaskDto, BOARD_ID);
        inOrder.verify(reminderConverter).map(reminder, TASK_ID, ACCOUNT_ID);
        inOrder.verify(taskReminderOperationService).initializeTaskReminders(initializeTaskRemindersVo);
        inOrder.verifyNoMoreInteractions();
        verify(projectAccessValidator, never()).validateProjectAccess(ASSIGNEE_ID, PROJECT_ID);
    }

    @Test
    void should_refuse_initialization_when_account_is_not_in_workspace() {
        TaskInitializeRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectRetrieveService, projectAccessValidator, taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_project_is_not_active() {
        TaskInitializeRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(false);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectAccessValidator, taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_account_has_no_project_access() {
        TaskInitializeRequest request = buildRequest();
        givenSessionAndActiveProject();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_assigned_date_is_after_due_date() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedDate(ZonedDateTime.parse("2026-12-12T09:00:00Z"));
        request.setDueDate(ZonedDateTime.parse("2026-12-10T09:00:00Z"));
        givenSessionAndActiveProject();

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.init.assigned-date-after-due-date");

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_initialization_when_account_has_no_board_access() {
        TaskInitializeRequest request = buildRequest();
        request.setBoardId(BOARD_ID);
        givenSessionAndActiveProject();
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardAccess(BOARD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService, taskActivityService);
    }

    @Test
    void should_refuse_subtask_initialization_when_parent_task_is_in_another_project() {
        TaskInitializeRequest request = buildRequest();
        request.setSubTaskOf(PARENT_TASK_ID);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, OTHER_PROJECT_ID);
        givenSessionAndActiveProject();
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskAccessValidator, taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_subtask_initialization_when_parent_task_is_in_another_workspace() {
        TaskInitializeRequest request = buildRequest();
        request.setSubTaskOf(PARENT_TASK_ID);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, PROJECT_ID);
        parentTaskDto.setWorkspaceId("workspace-2");
        givenSessionAndActiveProject();
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskAccessValidator, taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_subtask_initialization_before_anything_is_written_when_parent_task_is_hidden_from_account() {
        TaskInitializeRequest request = buildRequest();
        request.setSubTaskOf(PARENT_TASK_ID);
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, PROJECT_ID);
        givenSessionAndActiveProject();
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
        TaskDto parentTaskDto = buildTaskDto(PARENT_TASK_ID, PROJECT_ID);
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        givenSessionAndActiveProject();
        givenTaskIsInitialized(request, taskInitializeVo);
        when(taskRetrieveService.retrievePlain(PARENT_TASK_ID)).thenReturn(parentTaskDto);

        taskInitializeManager.initializeTask(request);

        verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, parentTaskDto);
        verify(taskInitializeService).initializeTaskAndReturnTaskId(taskInitializeVo);
    }

    @Test
    void should_refuse_initialization_when_topic_is_in_another_project() {
        TaskInitializeRequest request = buildRequest();
        request.setTopicId(TOPIC_ID);
        TopicDto topicDto = buildTopicDto(OTHER_PROJECT_ID, WORKSPACE_ID);
        givenSessionAndActiveProject();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_initialization_when_topic_is_in_another_workspace() {
        TaskInitializeRequest request = buildRequest();
        request.setTopicId(TOPIC_ID);
        TopicDto topicDto = buildTopicDto(PROJECT_ID, "workspace-2");
        givenSessionAndActiveProject();
        when(topicRetrieveService.retrieve(TOPIC_ID)).thenReturn(topicDto);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_refuse_initialization_before_anything_is_written_when_assignee_is_not_project_member() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedTo(ASSIGNEE_ID);
        givenSessionAndActiveProject();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectMember(ASSIGNEE_ID, PROJECT_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_validate_assignee_as_workspace_member_and_project_member_without_project_access_check() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedTo(ASSIGNEE_ID);
        givenSessionAndActiveProject();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verify(workspaceValidator).validateHasAccess(ASSIGNEE_ID, WORKSPACE_ID);
        verify(projectAccessValidator).validateProjectMember(ASSIGNEE_ID, PROJECT_ID);
        verify(projectAccessValidator, never()).validateProjectAccess(ASSIGNEE_ID, PROJECT_ID);
    }

    @Test
    void should_skip_assignee_validation_when_assignee_is_blank() {
        TaskInitializeRequest request = buildRequest();
        request.setAssignedTo(" ");
        givenSessionAndActiveProject();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verify(workspaceValidator, never()).validateHasAccess(" ", WORKSPACE_ID);
        verify(projectAccessValidator, never()).validateProjectMember(any(), any());
    }

    @Test
    void should_refuse_initialization_when_a_collaborator_has_no_project_access() {
        TaskInitializeRequest request = buildRequest();
        request.setCollaboratorIds(List.of(COLLABORATOR_ID));
        givenSessionAndActiveProject();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateAllHasProjectAccess(List.of(COLLABORATOR_ID), PROJECT_ID);

        assertThatThrownBy(() -> taskInitializeManager.initializeTask(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeVoConverter, taskInitializeService);
    }

    @Test
    void should_skip_collaborator_validation_when_collaborator_list_is_empty() {
        TaskInitializeRequest request = buildRequest();
        request.setCollaboratorIds(List.of());
        givenSessionAndActiveProject();
        givenTaskIsInitialized(request, new TaskInitializeVo());

        taskInitializeManager.initializeTask(request);

        verify(workspaceValidator, never()).validateAllHasAccess(any(), any());
        verify(projectAccessValidator, never()).validateAllHasProjectAccess(any(), any());
    }

    @Test
    void should_refuse_initialization_before_anything_is_written_when_assigned_date_reminder_has_no_assigned_date() {
        TaskInitializeReminderRequest reminder = new TaskInitializeReminderRequest();
        reminder.setBeforeAssignedDate(true);
        TaskInitializeRequest request = buildRequest();
        request.setReminder(reminder);
        givenSessionAndActiveProject();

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
        givenSessionAndActiveProject();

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
        givenSessionAndActiveProject();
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
        givenSessionAndActiveProject();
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
        givenSessionAndActiveProject();
        givenTaskIsInitialized(request, new TaskInitializeVo());
        when(reminderConverter.map(reminder, TASK_ID, ACCOUNT_ID)).thenReturn(initializeTaskRemindersVo);

        taskInitializeManager.initializeTask(request);

        verify(taskReminderOperationService).initializeTaskReminders(initializeTaskRemindersVo);
    }

    private void givenSessionAndActiveProject() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(true);
    }

    private void givenTaskIsInitialized(TaskInitializeRequest request, TaskInitializeVo taskInitializeVo) {
        TaskDto initializedTaskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        when(taskInitializeVoConverter.map(request)).thenReturn(taskInitializeVo);
        when(taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo)).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(initializedTaskDto);
    }

    private TaskInitializeRequest buildRequest() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle("Release");
        return request;
    }

    private TaskDto buildTaskDto(String taskId, String projectId) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(taskId);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setProjectId(projectId);
        return taskDto;
    }

    private TopicDto buildTopicDto(String projectId, String workspaceId) {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId(TOPIC_ID);
        topicDto.setProjectId(projectId);
        topicDto.setWorkspaceId(workspaceId);
        return topicDto;
    }

    @Test
    void should_throw_exception_when_new_task_lacks_value_of_required_custom_field() {
        TaskInitializeManager managerWithRealCustomFieldCollaborators = managerWithRealCustomFieldCollaborators();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(true);
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID)).thenReturn(List.of(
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
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(true);
        when(taskInitializeService.initializeTaskAndReturnTaskId(any(TaskInitializeVo.class))).thenReturn(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(buildTaskDto(TASK_ID, PROJECT_ID));
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID)).thenReturn(List.of(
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
                projectRetrieveService,
                sessionInfoService,
                workspaceValidator,
                projectAccessValidator,
                Mappers.getMapper(TaskInitializeVoConverter.class),
                taskActivityService,
                taskBoardAccessValidator,
                taskRetrieveService,
                topicRetrieveService,
                taskReminderOperationService,
                reminderConverter,
                taskCustomFieldRetrieveService,
                new TaskCustomFieldValueValidator(projectMemberRetrieveService),
                Mappers.getMapper(TaskCustomFieldVoConverter.class),
                taskProjectVisibilityMaskService,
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
