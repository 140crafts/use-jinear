package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.task.TaskAssigneeUpdateVo;
import co.jinear.core.model.vo.task.TaskDatesUpdateVo;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class TaskBatchUpdateServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TIME_ZONE = "Europe/Istanbul";
    private static final String FIRST_TASK_ID = "task-1";
    private static final String SECOND_TASK_ID = "task-2";
    private static final String STATUS_ID = "status-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String ASSIGNEE_ID = "assignee-1";
    private static final String REMINDERS_PASSIVE_ID = "passive-1";

    @Mock
    private TaskUpdateService taskUpdateService;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private PassiveService passiveService;
    @Captor
    private ArgumentCaptor<TaskAssigneeUpdateVo> taskAssigneeUpdateVoCaptor;

    private final TaskDto firstTaskBefore = buildTaskDto(FIRST_TASK_ID);
    private final TaskDto secondTaskBefore = buildTaskDto(SECOND_TASK_ID);
    private final TaskDto firstTaskAfter = buildTaskDto(FIRST_TASK_ID);
    private final TaskDto secondTaskAfter = buildTaskDto(SECOND_TASK_ID);
    private final List<TaskDto> taskDtosBeforeUpdate = List.of(firstTaskBefore, secondTaskBefore);

    private TaskBatchUpdateService taskBatchUpdateService;

    @BeforeEach
    void setUp() {
        taskBatchUpdateService = new TaskBatchUpdateService(
                taskUpdateService,
                taskActivityService,
                passiveService
        );
    }

    @Test
    void should_update_status_and_create_activity_of_each_task_and_give_only_cancelled_reminders_to_account() {
        when(taskUpdateService.updateTaskWorkflow(FIRST_TASK_ID, STATUS_ID)).thenReturn(buildUpdateTaskWorkflowDto(firstTaskAfter, REMINDERS_PASSIVE_ID));
        when(taskUpdateService.updateTaskWorkflow(SECOND_TASK_ID, STATUS_ID)).thenReturn(buildUpdateTaskWorkflowDto(secondTaskAfter, null));
        when(taskActivityService.initializeStatusUpdateActivityWithoutNotification(ACCOUNT_ID, SESSION_ID, firstTaskBefore, firstTaskAfter)).thenReturn(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);
        when(taskActivityService.initializeStatusUpdateActivityWithoutNotification(ACCOUNT_ID, SESSION_ID, secondTaskBefore, secondTaskAfter)).thenReturn(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);

        List<ChangedTaskDto> changedTasks = taskBatchUpdateService.updateWorkflowStatusOfEachTask(ACCOUNT_ID, SESSION_ID, taskDtosBeforeUpdate, STATUS_ID);

        assertThatEachTaskHasActivityTypes(changedTasks, List.of(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS), List.of(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS));
        verify(passiveService).assignOwnership(REMINDERS_PASSIVE_ID, ACCOUNT_ID);
        verifyNoMoreInteractions(passiveService);
    }

    @Test
    void should_update_topic_and_create_activity_of_each_task() {
        when(taskUpdateService.updateTaskTopicWhileCallerHoldsTopicLock(FIRST_TASK_ID, TOPIC_ID)).thenReturn(firstTaskAfter);
        when(taskUpdateService.updateTaskTopicWhileCallerHoldsTopicLock(SECOND_TASK_ID, TOPIC_ID)).thenReturn(secondTaskAfter);
        when(taskActivityService.initializeTopicUpdateActivityWithoutNotification(ACCOUNT_ID, SESSION_ID, firstTaskBefore, firstTaskAfter)).thenReturn(WorkspaceActivityType.TASK_UPDATE_TOPIC);
        when(taskActivityService.initializeTopicUpdateActivityWithoutNotification(ACCOUNT_ID, SESSION_ID, secondTaskBefore, secondTaskAfter)).thenReturn(WorkspaceActivityType.TASK_UPDATE_TOPIC);

        List<ChangedTaskDto> changedTasks = taskBatchUpdateService.updateTopicOfEachTaskWhileCallerHoldsTopicLock(ACCOUNT_ID, SESSION_ID, taskDtosBeforeUpdate, TOPIC_ID);

        assertThatEachTaskHasActivityTypes(changedTasks, List.of(WorkspaceActivityType.TASK_UPDATE_TOPIC), List.of(WorkspaceActivityType.TASK_UPDATE_TOPIC));
    }

    @Test
    void should_update_assignee_and_create_activity_of_each_task() {
        when(taskUpdateService.updateTaskAssignee(any())).thenReturn(firstTaskAfter, secondTaskAfter);
        when(taskActivityService.initializeAssigneeUpdateActivityWithoutNotification(ACCOUNT_ID, SESSION_ID, firstTaskBefore, firstTaskAfter)).thenReturn(WorkspaceActivityType.TASK_CHANGE_ASSIGNEE);
        when(taskActivityService.initializeAssigneeUpdateActivityWithoutNotification(ACCOUNT_ID, SESSION_ID, secondTaskBefore, secondTaskAfter)).thenReturn(WorkspaceActivityType.TASK_CHANGE_ASSIGNEE);

        List<ChangedTaskDto> changedTasks = taskBatchUpdateService.updateAssigneeOfEachTask(ACCOUNT_ID, SESSION_ID, taskDtosBeforeUpdate, ASSIGNEE_ID);

        assertThatEachTaskHasActivityTypes(changedTasks, List.of(WorkspaceActivityType.TASK_CHANGE_ASSIGNEE), List.of(WorkspaceActivityType.TASK_CHANGE_ASSIGNEE));
        verify(taskUpdateService, times(2)).updateTaskAssignee(taskAssigneeUpdateVoCaptor.capture());
        assertThat(taskAssigneeUpdateVoCaptor.getAllValues())
                .extracting(TaskAssigneeUpdateVo::getTaskId, TaskAssigneeUpdateVo::getAssigneeId)
                .containsExactly(tuple(FIRST_TASK_ID, ASSIGNEE_ID), tuple(SECOND_TASK_ID, ASSIGNEE_ID));
    }

    @Test
    void should_update_each_task_with_its_own_dates_and_keep_activity_types_of_each_task() {
        TaskDatesUpdateVo datesOfFirstTask = buildTaskDatesUpdateVo(FIRST_TASK_ID);
        TaskDatesUpdateVo datesOfSecondTask = buildTaskDatesUpdateVo(SECOND_TASK_ID);
        when(taskUpdateService.updateTaskDates(datesOfFirstTask)).thenReturn(firstTaskAfter);
        when(taskUpdateService.updateTaskDates(datesOfSecondTask)).thenReturn(secondTaskAfter);
        when(taskActivityService.initializeDatesUpdateActivitiesWithoutNotification(ACCOUNT_ID, SESSION_ID, firstTaskBefore, firstTaskAfter, TIME_ZONE)).thenReturn(List.of());
        when(taskActivityService.initializeDatesUpdateActivitiesWithoutNotification(ACCOUNT_ID, SESSION_ID, secondTaskBefore, secondTaskAfter, TIME_ZONE)).thenReturn(List.of(WorkspaceActivityType.TASK_CHANGE_DUE_DATE));

        List<ChangedTaskDto> changedTasks = taskBatchUpdateService.updateDatesOfEachTask(ACCOUNT_ID, SESSION_ID, taskDtosBeforeUpdate, List.of(datesOfSecondTask, datesOfFirstTask), TIME_ZONE);

        assertThatEachTaskHasActivityTypes(changedTasks, List.of(), List.of(WorkspaceActivityType.TASK_CHANGE_DUE_DATE));
    }

    private void assertThatEachTaskHasActivityTypes(List<ChangedTaskDto> changedTasks, List<WorkspaceActivityType> typesOfFirstTask, List<WorkspaceActivityType> typesOfSecondTask) {
        assertThat(changedTasks)
                .extracting(ChangedTaskDto::getTaskDto, ChangedTaskDto::getWorkspaceActivityTypes)
                .containsExactly(tuple(firstTaskAfter, typesOfFirstTask), tuple(secondTaskAfter, typesOfSecondTask));
    }

    private UpdateTaskWorkflowDto buildUpdateTaskWorkflowDto(TaskDto taskDto, String remindersPassiveId) {
        UpdateTaskWorkflowDto updateTaskWorkflowDto = new UpdateTaskWorkflowDto();
        updateTaskWorkflowDto.setTaskDto(taskDto);
        updateTaskWorkflowDto.setRemindersPassiveId(remindersPassiveId);
        return updateTaskWorkflowDto;
    }

    private TaskDatesUpdateVo buildTaskDatesUpdateVo(String taskId) {
        TaskDatesUpdateVo taskDatesUpdateVo = new TaskDatesUpdateVo();
        taskDatesUpdateVo.setTaskId(taskId);
        return taskDatesUpdateVo;
    }

    private static TaskDto buildTaskDto(String taskId) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(taskId);
        return taskDto;
    }
}
