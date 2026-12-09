package co.jinear.core.service.reminder.process.strategy.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.ReminderJobConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import co.jinear.core.model.vo.reminder.InitializeReminderJobVo;
import co.jinear.core.service.reminder.job.ReminderJobDateCalculatorService;
import co.jinear.core.service.reminder.job.ReminderJobOperationService;
import co.jinear.core.service.reminder.job.ReminderJobRetrieveService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.task.reminder.TaskReminderRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReminderJobProcessStrategyTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String REMINDER_ID = "reminder-1";
    private static final String REMINDER_JOB_ID = "job-1";
    private static final String TASK_REMINDER_ID = "task-reminder-1";
    private static final ZonedDateTime NEXT_DATE = ZonedDateTime.parse("2027-03-02T09:00:00Z");

    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private ReminderJobRetrieveService reminderJobRetrieveService;
    @Mock
    private ReminderJobOperationService reminderJobOperationService;
    @Mock
    private ReminderJobDateCalculatorService reminderJobDateCalculatorService;
    @Mock
    private ReminderJobConverter reminderJobConverter;
    @Mock
    private TaskReminderRetrieveService taskReminderRetrieveService;
    @Mock
    private TaskReminderOperationService taskReminderOperationService;
    @Mock
    private TaskReminderAccountReachOutService taskReminderAccountReachOutService;

    private TaskReminderJobProcessStrategy taskReminderJobProcessStrategy;

    @BeforeEach
    void setUp() {
        taskReminderJobProcessStrategy = new TaskReminderJobProcessStrategy(
                taskRetrieveService,
                reminderJobRetrieveService,
                reminderJobOperationService,
                reminderJobDateCalculatorService,
                reminderJobConverter,
                taskReminderRetrieveService,
                taskReminderOperationService,
                taskReminderAccountReachOutService
        );
    }

    @Test
    void should_handle_task_reminder_type() {
        ReminderType result = taskReminderJobProcessStrategy.getType();

        assertThat(result).isEqualTo(ReminderType.TASK);
    }

    @Test
    void should_notify_complete_job_and_schedule_next_job_when_reminder_repeats() {
        ReminderJobDto reminderJobDto = job(null);
        TaskDto taskDto = stubTask();
        TaskReminderDto taskReminderDto = stubTaskReminder();
        InitializeReminderJobVo nextJobVo = new InitializeReminderJobVo();
        when(reminderJobDateCalculatorService.calculateNextDate(reminderJobDto)).thenReturn(Optional.of(NEXT_DATE));
        when(reminderJobRetrieveService.checkIfAnyReminderJobExistsForReminderAtDate(REMINDER_ID, NEXT_DATE)).thenReturn(false);
        when(reminderJobConverter.map(NEXT_DATE, REMINDER_ID, ReminderJobStatus.PENDING)).thenReturn(nextJobVo);

        taskReminderJobProcessStrategy.process(reminderJobDto);

        InOrder inOrder = Mockito.inOrder(taskReminderAccountReachOutService, reminderJobOperationService);
        inOrder.verify(taskReminderAccountReachOutService).notify(taskDto, taskReminderDto, reminderJobDto);
        inOrder.verify(reminderJobOperationService).updateReminderJobStatus(REMINDER_JOB_ID, ReminderJobStatus.COMPLETED);
        inOrder.verify(reminderJobOperationService).initializeReminderJob(nextJobVo);
        verifyNoInteractions(taskReminderOperationService);
    }

    @Test
    void should_passivize_task_reminder_when_reminder_does_not_repeat() {
        ReminderJobDto reminderJobDto = job(null);
        stubTask();
        stubTaskReminder();
        when(reminderJobDateCalculatorService.calculateNextDate(reminderJobDto)).thenReturn(Optional.empty());

        taskReminderJobProcessStrategy.process(reminderJobDto);

        Mockito.verify(reminderJobOperationService).updateReminderJobStatus(REMINDER_JOB_ID, ReminderJobStatus.COMPLETED);
        Mockito.verify(taskReminderOperationService).passivizeTaskReminder(TASK_REMINDER_ID);
        Mockito.verify(reminderJobOperationService, never()).initializeReminderJob(Mockito.any());
    }

    @Test
    void should_passivize_task_reminder_when_next_date_is_after_repeat_end() {
        ReminderJobDto reminderJobDto = job(NEXT_DATE.minusHours(1));
        stubTask();
        stubTaskReminder();
        when(reminderJobDateCalculatorService.calculateNextDate(reminderJobDto)).thenReturn(Optional.of(NEXT_DATE));

        taskReminderJobProcessStrategy.process(reminderJobDto);

        Mockito.verify(taskReminderOperationService).passivizeTaskReminder(TASK_REMINDER_ID);
        Mockito.verify(reminderJobOperationService, never()).initializeReminderJob(Mockito.any());
        verifyNoInteractions(reminderJobRetrieveService);
    }

    @Test
    void should_schedule_next_job_when_next_date_equals_repeat_end() {
        ReminderJobDto reminderJobDto = job(NEXT_DATE);
        stubTask();
        stubTaskReminder();
        InitializeReminderJobVo nextJobVo = new InitializeReminderJobVo();
        when(reminderJobDateCalculatorService.calculateNextDate(reminderJobDto)).thenReturn(Optional.of(NEXT_DATE));
        when(reminderJobRetrieveService.checkIfAnyReminderJobExistsForReminderAtDate(REMINDER_ID, NEXT_DATE)).thenReturn(false);
        when(reminderJobConverter.map(NEXT_DATE, REMINDER_ID, ReminderJobStatus.PENDING)).thenReturn(nextJobVo);

        taskReminderJobProcessStrategy.process(reminderJobDto);

        Mockito.verify(reminderJobOperationService).initializeReminderJob(nextJobVo);
        verifyNoInteractions(taskReminderOperationService);
    }

    @Test
    void should_not_duplicate_job_when_one_exists_at_next_date() {
        ReminderJobDto reminderJobDto = job(null);
        stubTask();
        stubTaskReminder();
        when(reminderJobDateCalculatorService.calculateNextDate(reminderJobDto)).thenReturn(Optional.of(NEXT_DATE));
        when(reminderJobRetrieveService.checkIfAnyReminderJobExistsForReminderAtDate(REMINDER_ID, NEXT_DATE)).thenReturn(true);

        taskReminderJobProcessStrategy.process(reminderJobDto);

        Mockito.verify(reminderJobOperationService, never()).initializeReminderJob(Mockito.any());
        verifyNoInteractions(taskReminderOperationService, reminderJobConverter);
    }

    @Test
    void should_mark_job_as_failed_when_task_reminder_does_not_exist() {
        ReminderJobDto reminderJobDto = job(null);
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(taskReminderRetrieveService.retrieveByTaskIdAndReminderIdOptional(TASK_ID, REMINDER_ID)).thenReturn(Optional.empty());

        taskReminderJobProcessStrategy.process(reminderJobDto);

        Mockito.verify(reminderJobOperationService).updateReminderJobStatus(REMINDER_JOB_ID, ReminderJobStatus.FAILED);
        verifyNoInteractions(taskReminderAccountReachOutService, reminderJobDateCalculatorService);
    }

    @Test
    void should_throw_exception_when_job_has_no_reminder() {
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setReminderJobId(REMINDER_JOB_ID);

        assertThatThrownBy(() -> taskReminderJobProcessStrategy.process(reminderJobDto))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(reminderJobOperationService, taskReminderAccountReachOutService);
    }

    private ReminderJobDto job(ZonedDateTime repeatEnd) {
        ReminderDto reminderDto = new ReminderDto();
        reminderDto.setReminderId(REMINDER_ID);
        reminderDto.setRelatedObjectId(TASK_ID);
        reminderDto.setType(ReminderType.TASK);
        reminderDto.setRepeatEnd(repeatEnd);
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setReminderJobId(REMINDER_JOB_ID);
        reminderJobDto.setReminderId(REMINDER_ID);
        reminderJobDto.setReminder(reminderDto);
        return reminderJobDto;
    }

    private TaskDto stubTask() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        return taskDto;
    }

    private TaskReminderDto stubTaskReminder() {
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        taskReminderDto.setTaskReminderId(TASK_REMINDER_ID);
        when(taskReminderRetrieveService.retrieveByTaskIdAndReminderIdOptional(TASK_ID, REMINDER_ID)).thenReturn(Optional.of(taskReminderDto));
        return taskReminderDto;
    }
}
