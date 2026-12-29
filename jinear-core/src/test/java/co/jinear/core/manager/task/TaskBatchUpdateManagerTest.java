package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDatesUpdateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.request.task.TaskBatchAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchDatesUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchTopicUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchWorkflowStatusUpdateRequest;
import co.jinear.core.model.request.task.TaskIdWithDatesUpdateRequest;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskBatchUpdateManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TIME_ZONE = "Europe/Istanbul";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String FIRST_TASK_ID = "task-1";
    private static final String SECOND_TASK_ID = "task-2";
    private static final String NEW_ID = "new-value";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskUpdateValidator taskUpdateValidator;
    @Mock
    private TaskBatchUpdateService taskBatchUpdateService;
    @Mock
    private TaskBatchTopicUpdateService taskBatchTopicUpdateService;
    @Mock
    private TaskReachOutService taskReachOutService;
    @Mock
    private TaskDatesUpdateVoConverter taskDatesUpdateVoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Captor
    private ArgumentCaptor<NotifySubscribersOfChangedTasksVo> notifySubscribersOfChangedTasksVoCaptor;

    private final TaskDto firstTask = buildTaskDto(FIRST_TASK_ID);
    private final TaskDto secondTask = buildTaskDto(SECOND_TASK_ID);
    private final List<TaskDto> bothTasks = List.of(firstTask, secondTask);

    private TaskBatchUpdateManager taskBatchUpdateManager;

    @BeforeEach
    void setUp() {
        taskBatchUpdateManager = new TaskBatchUpdateManager(
                sessionInfoService,
                taskRetrieveService,
                taskAccessValidator,
                taskUpdateValidator,
                taskBatchUpdateService,
                taskBatchTopicUpdateService,
                taskReachOutService,
                taskDatesUpdateVoConverter,
                accountRetrieveService
        );
    }

    @Test
    void should_update_only_tasks_with_another_status_and_then_notify_once() {
        secondTask.setWorkflowStatusId(NEW_ID);
        ChangedTaskDto changedTask = new ChangedTaskDto(firstTask, List.of(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS));
        givenSessionAndTasks();
        when(taskBatchUpdateService.updateWorkflowStatusOfEachTask(ACCOUNT_ID, SESSION_ID, List.of(firstTask), NEW_ID)).thenReturn(List.of(changedTask));

        taskBatchUpdateManager.updateWorkflowStatusOfEachTask(buildStatusRequest());

        InOrder inOrder = inOrder(taskAccessValidator, taskUpdateValidator, taskBatchUpdateService, taskReachOutService);
        inOrder.verify(taskAccessValidator).validateAccessToEachTaskOfWorkspace(ACCOUNT_ID, WORKSPACE_ID, bothTasks);
        inOrder.verify(taskUpdateValidator).validateWorkflowStatusIsInEachTaskProject(NEW_ID, Set.of(PROJECT_ID));
        inOrder.verify(taskBatchUpdateService).updateWorkflowStatusOfEachTask(ACCOUNT_ID, SESSION_ID, List.of(firstTask), NEW_ID);
        inOrder.verify(taskReachOutService).notifySubscribersOfChangedTasks(notifySubscribersOfChangedTasksVoCaptor.capture());
        inOrder.verifyNoMoreInteractions();
        NotifySubscribersOfChangedTasksVo notifyVo = notifySubscribersOfChangedTasksVoCaptor.getValue();
        assertThat(notifyVo.getChangedTasks()).containsExactly(changedTask);
        assertThat(notifyVo.getPerformingAccountSessionId()).isEqualTo(SESSION_ID);
    }

    @Test
    void should_update_no_task_when_account_has_no_access_to_one_task() {
        givenSessionAndTasks();
        doThrow(new NoAccessException()).when(taskAccessValidator).validateAccessToEachTaskOfWorkspace(ACCOUNT_ID, WORKSPACE_ID, bothTasks);

        assertThatThrownBy(() -> taskBatchUpdateManager.updateWorkflowStatusOfEachTask(buildStatusRequest()))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskUpdateValidator, taskBatchUpdateService, taskReachOutService);
    }

    @Test
    void should_set_topic_of_each_task_after_topic_is_validated() {
        givenSessionAndTasks();

        taskBatchUpdateManager.updateTopicOfEachTask(buildTopicRequest(NEW_ID));

        InOrder inOrder = inOrder(taskUpdateValidator, taskBatchTopicUpdateService);
        inOrder.verify(taskUpdateValidator).validateTopicIsInEachTaskProject(NEW_ID, Set.of(PROJECT_ID));
        inOrder.verify(taskBatchTopicUpdateService).setTopicOfEachTask(ACCOUNT_ID, SESSION_ID, bothTasks, NEW_ID);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(taskReachOutService);
    }

    @Test
    void should_remove_topic_of_tasks_that_have_one() {
        firstTask.setTopicId("topic-1");
        givenSessionAndTasks();

        taskBatchUpdateManager.updateTopicOfEachTask(buildTopicRequest(null));

        verify(taskBatchTopicUpdateService).removeTopicOfEachTask(ACCOUNT_ID, SESSION_ID, List.of(firstTask));
        verifyNoInteractions(taskUpdateValidator);
    }

    @Test
    void should_refuse_assignee_before_the_update_when_assignee_is_not_member_of_one_project() {
        givenSessionAndTasks();
        doThrow(new NoAccessException()).when(taskUpdateValidator).validateAssigneeIsWorkspaceMemberAndMemberOfEachTaskProject(NEW_ID, WORKSPACE_ID, Set.of(PROJECT_ID));

        assertThatThrownBy(() -> taskBatchUpdateManager.updateAssigneeOfEachTask(buildAssigneeRequest(NEW_ID)))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBatchUpdateService, taskReachOutService);
    }

    @Test
    void should_unassign_each_assigned_task_without_assignee_validation() {
        secondTask.setAssignedTo("assignee-1");
        givenSessionAndTasks();

        taskBatchUpdateManager.updateAssigneeOfEachTask(buildAssigneeRequest(null));

        verify(taskBatchUpdateService).updateAssigneeOfEachTask(ACCOUNT_ID, SESSION_ID, List.of(secondTask), null);
        verifyNoInteractions(taskUpdateValidator);
    }

    @Test
    void should_update_dates_and_notify_only_about_tasks_with_a_changed_date() {
        TaskIdWithDatesUpdateRequest datesOfFirstTask = buildDates(FIRST_TASK_ID);
        TaskIdWithDatesUpdateRequest datesOfSecondTask = buildDates(SECOND_TASK_ID);
        TaskDatesUpdateVo firstVo = new TaskDatesUpdateVo();
        TaskDatesUpdateVo secondVo = new TaskDatesUpdateVo();
        ChangedTaskDto notChangedTask = new ChangedTaskDto(firstTask, List.of());
        ChangedTaskDto changedTask = new ChangedTaskDto(secondTask, List.of(WorkspaceActivityType.TASK_CHANGE_DUE_DATE));
        givenSessionAndTasks();
        givenAccountTimeZone();
        when(taskDatesUpdateVoConverter.map(datesOfFirstTask, FIRST_TASK_ID)).thenReturn(firstVo);
        when(taskDatesUpdateVoConverter.map(datesOfSecondTask, SECOND_TASK_ID)).thenReturn(secondVo);
        when(taskBatchUpdateService.updateDatesOfEachTask(ACCOUNT_ID, SESSION_ID, bothTasks, List.of(firstVo, secondVo), TIME_ZONE)).thenReturn(List.of(notChangedTask, changedTask));

        taskBatchUpdateManager.updateDatesOfEachTask(buildDatesRequest(datesOfFirstTask, datesOfSecondTask));

        verify(taskUpdateValidator).validateDueDateIsAfterAssignedDate(datesOfFirstTask, TIME_ZONE);
        verify(taskUpdateValidator).validateDueDateIsAfterAssignedDate(datesOfSecondTask, TIME_ZONE);
        verify(taskReachOutService).notifySubscribersOfChangedTasks(notifySubscribersOfChangedTasksVoCaptor.capture());
        assertThat(notifySubscribersOfChangedTasksVoCaptor.getValue().getChangedTasks()).containsExactly(changedTask);
    }

    @Test
    void should_update_no_dates_when_dates_of_one_task_are_in_wrong_order() {
        TaskIdWithDatesUpdateRequest datesOfFirstTask = buildDates(FIRST_TASK_ID);
        TaskIdWithDatesUpdateRequest datesOfSecondTask = buildDates(SECOND_TASK_ID);
        givenSessionAndTasks();
        givenAccountTimeZone();
        lenient().doThrow(new BusinessException("task.reminder.due-date-not-future")).when(taskUpdateValidator).validateDueDateIsAfterAssignedDate(datesOfSecondTask, TIME_ZONE);

        assertThatThrownBy(() -> taskBatchUpdateManager.updateDatesOfEachTask(buildDatesRequest(datesOfFirstTask, datesOfSecondTask)))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskBatchUpdateService, taskReachOutService);
    }

    @Test
    void should_refuse_two_sets_of_dates_for_one_task() {
        TaskBatchDatesUpdateRequest request = buildDatesRequest(buildDates(FIRST_TASK_ID), buildDates(FIRST_TASK_ID));

        assertThatThrownBy(() -> taskBatchUpdateManager.updateDatesOfEachTask(request))
                .isInstanceOf(NotValidException.class)
                .hasMessage("task.batch-update.task-given-more-than-once");

        verifyNoInteractions(taskRetrieveService, taskBatchUpdateService, taskReachOutService);
    }

    private void givenSessionAndTasks() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskRetrieveService.retrieveEachPlainOrderedByTaskId(WORKSPACE_ID, Set.of(FIRST_TASK_ID, SECOND_TASK_ID))).thenReturn(bothTasks);
    }

    private void givenAccountTimeZone() {
        PlainAccountProfileDto accountProfileDto = new PlainAccountProfileDto();
        accountProfileDto.setTimeZone(TIME_ZONE);
        when(accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID)).thenReturn(accountProfileDto);
    }

    private TaskBatchWorkflowStatusUpdateRequest buildStatusRequest() {
        TaskBatchWorkflowStatusUpdateRequest request = new TaskBatchWorkflowStatusUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of(FIRST_TASK_ID, SECOND_TASK_ID, FIRST_TASK_ID));
        request.setWorkflowStatusId(NEW_ID);
        return request;
    }

    private TaskBatchTopicUpdateRequest buildTopicRequest(String topicId) {
        TaskBatchTopicUpdateRequest request = new TaskBatchTopicUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of(FIRST_TASK_ID, SECOND_TASK_ID));
        request.setTopicId(topicId);
        return request;
    }

    private TaskBatchAssigneeUpdateRequest buildAssigneeRequest(String assigneeId) {
        TaskBatchAssigneeUpdateRequest request = new TaskBatchAssigneeUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of(FIRST_TASK_ID, SECOND_TASK_ID));
        request.setAssigneeId(assigneeId);
        return request;
    }

    private TaskBatchDatesUpdateRequest buildDatesRequest(TaskIdWithDatesUpdateRequest... datesOfTasks) {
        TaskBatchDatesUpdateRequest request = new TaskBatchDatesUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setDatesOfTasks(List.of(datesOfTasks));
        return request;
    }

    private TaskIdWithDatesUpdateRequest buildDates(String taskId) {
        TaskIdWithDatesUpdateRequest datesOfTask = new TaskIdWithDatesUpdateRequest();
        datesOfTask.setTaskId(taskId);
        return datesOfTask;
    }

    private static TaskDto buildTaskDto(String taskId) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(taskId);
        taskDto.setProjectId(PROJECT_ID);
        return taskDto;
    }
}
