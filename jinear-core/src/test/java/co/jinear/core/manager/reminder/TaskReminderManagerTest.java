package co.jinear.core.manager.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskReminderScheduleDto;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.request.reminder.TaskReminderInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.reminder.ReminderJobResponse;
import co.jinear.core.model.response.reminder.ReminderResponse;
import co.jinear.core.model.vo.task.InitializeTaskRemindersVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.reminder.job.ReminderJobRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.task.reminder.TaskReminderRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReminderManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String TASK_REMINDER_ID = "task-reminder-1";
    private static final String REMINDER_ID = "reminder-1";

    @Mock
    private ReminderConverter reminderConverter;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskReminderOperationService taskReminderOperationService;
    @Mock
    private TaskReminderRetrieveService taskReminderRetrieveService;
    @Mock
    private ReminderJobRetrieveService reminderJobRetrieveService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskActivityService taskActivityService;

    private TaskReminderManager taskReminderManager;

    @BeforeEach
    void setUp() {
        taskReminderManager = new TaskReminderManager(
                reminderConverter,
                sessionInfoService,
                taskAccessValidator,
                taskReminderOperationService,
                taskReminderRetrieveService,
                reminderJobRetrieveService,
                taskRetrieveService,
                taskActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_initialize_task_reminders_and_their_activities_after_task_access_is_validated() {
        TaskReminderInitializeRequest request = new TaskReminderInitializeRequest();
        request.setTaskId(TASK_ID);
        InitializeTaskRemindersVo initializeTaskRemindersVo = new InitializeTaskRemindersVo();
        ReminderDto reminderDto = new ReminderDto();
        List<ReminderDto> reminders = List.of(reminderDto);
        TaskDto taskDto = stubTask();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(reminderConverter.map(request, TASK_ID, ACCOUNT_ID)).thenReturn(initializeTaskRemindersVo);
        when(taskReminderOperationService.initializeTaskReminders(initializeTaskRemindersVo)).thenReturn(reminders);

        ReminderResponse response = taskReminderManager.initializeTaskReminder(request);

        assertThat(response.getReminders()).containsExactly(reminderDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, reminderConverter, taskReminderOperationService, taskActivityService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(reminderConverter).map(request, TASK_ID, ACCOUNT_ID);
        inOrder.verify(taskReminderOperationService).initializeTaskReminders(initializeTaskRemindersVo);
        inOrder.verify(taskActivityService).initializeTaskRemindersInitializedActivities(ACCOUNT_ID, SESSION_ID, taskDto, reminders);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_initializing_reminders_without_task_access() {
        TaskReminderInitializeRequest request = new TaskReminderInitializeRequest();
        request.setTaskId(TASK_ID);
        TaskDto taskDto = stubTask();
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskReminderManager.initializeTaskReminder(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(reminderConverter, taskReminderOperationService, taskActivityService);
    }

    @Test
    void should_passivize_task_reminder_and_initialize_activity_after_task_access_is_validated() {
        TaskReminderDto taskReminderDto = taskReminderDto();
        TaskDto taskDto = stubTask();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskReminderRetrieveService.retrieve(TASK_REMINDER_ID)).thenReturn(taskReminderDto);

        BaseResponse response = taskReminderManager.passivizeTaskReminder(TASK_REMINDER_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskReminderRetrieveService, taskRetrieveService, taskAccessValidator, taskReminderOperationService, taskActivityService);
        inOrder.verify(taskReminderRetrieveService).retrieve(TASK_REMINDER_ID);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(taskReminderOperationService).passivizeTaskReminder(TASK_REMINDER_ID);
        inOrder.verify(taskActivityService).initializeTaskReminderRemovedActivity(ACCOUNT_ID, SESSION_ID, taskDto, taskReminderDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_passivizing_reminder_that_does_not_exist() {
        when(taskReminderRetrieveService.retrieve(TASK_REMINDER_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskReminderManager.passivizeTaskReminder(TASK_REMINDER_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(taskAccessValidator, taskReminderOperationService, taskActivityService);
    }

    @Test
    void should_throw_exception_when_passivizing_reminder_without_task_access() {
        when(taskReminderRetrieveService.retrieve(TASK_REMINDER_ID)).thenReturn(taskReminderDto());
        TaskDto taskDto = stubTask();
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskReminderManager.passivizeTaskReminder(TASK_REMINDER_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskReminderOperationService, taskActivityService);
    }

    @Test
    void should_retrieve_next_pending_job_after_task_access_is_validated() {
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        when(taskReminderRetrieveService.retrieve(TASK_REMINDER_ID)).thenReturn(taskReminderDto());
        when(taskReminderRetrieveService.retrieveNextPendingReminderJob(TASK_REMINDER_ID)).thenReturn(reminderJobDto);

        ReminderJobResponse response = taskReminderManager.retrieveNextJob(TASK_REMINDER_ID);

        assertThat(response.getReminderJobDto()).isSameAs(reminderJobDto);
        InOrder inOrder = Mockito.inOrder(taskReminderRetrieveService, taskAccessValidator);
        inOrder.verify(taskReminderRetrieveService).retrieve(TASK_REMINDER_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskReminderRetrieveService).retrieveNextPendingReminderJob(TASK_REMINDER_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_next_job_without_task_access() {
        when(taskReminderRetrieveService.retrieve(TASK_REMINDER_ID)).thenReturn(taskReminderDto());
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> taskReminderManager.retrieveNextJob(TASK_REMINDER_ID))
                .isInstanceOf(NoAccessException.class);

        Mockito.verify(taskReminderRetrieveService, Mockito.never()).retrieveNextPendingReminderJob(Mockito.any());
    }

    @Test
    void should_retrieve_schedules_with_next_remind_date_of_each_reminder() {
        ZonedDateTime nextRemindDate = ZonedDateTime.parse("2026-03-01T10:00:00Z");
        TaskReminderDto withPendingJob = taskReminderDto();
        TaskReminderDto withoutPendingJob = taskReminderDto();
        withoutPendingJob.setReminderId("reminder-2");
        when(taskReminderRetrieveService.retrieveAllWithRelatedTask(TASK_ID)).thenReturn(List.of(withPendingJob, withoutPendingJob));
        when(reminderJobRetrieveService.retrieveEarliestDates(List.of(REMINDER_ID, "reminder-2"), ReminderJobStatus.PENDING)).thenReturn(Map.of(REMINDER_ID, nextRemindDate));

        List<TaskReminderScheduleDto> schedules = taskReminderManager.retrieveTaskReminderSchedules(TASK_ID);

        assertThat(schedules)
                .extracting(TaskReminderScheduleDto::getTaskReminder, TaskReminderScheduleDto::getNextRemindDate)
                .containsExactly(
                        tuple(withPendingJob, nextRemindDate),
                        tuple(withoutPendingJob, null));
        Mockito.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_schedules_without_task_access() {
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> taskReminderManager.retrieveTaskReminderSchedules(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskReminderRetrieveService, reminderJobRetrieveService);
    }

    private TaskDto stubTask() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        return taskDto;
    }

    private TaskReminderDto taskReminderDto() {
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        taskReminderDto.setTaskReminderId(TASK_REMINDER_ID);
        taskReminderDto.setTaskId(TASK_ID);
        taskReminderDto.setReminderId(REMINDER_ID);
        return taskReminderDto;
    }
}
