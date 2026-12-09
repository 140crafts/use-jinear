package co.jinear.core.service.task.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.service.reminder.job.ReminderJobOperationService;
import co.jinear.core.service.reminder.job.ReminderJobRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReminderDateUpdateServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String TASK_REMINDER_ID = "task-reminder-1";
    private static final String REMINDER_ID = "reminder-1";
    private static final String REMINDER_JOB_ID = "reminder-job-1";
    private static final ZonedDateTime NEW_DATE = ZonedDateTime.parse("2027-03-01T09:00:00Z");

    @Mock
    private TaskReminderRetrieveService taskReminderRetrieveService;
    @Mock
    private ReminderJobRetrieveService reminderJobRetrieveService;
    @Mock
    private ReminderJobOperationService reminderJobOperationService;

    private TaskReminderDateUpdateService taskReminderDateUpdateService;

    @BeforeEach
    void setUp() {
        taskReminderDateUpdateService = new TaskReminderDateUpdateService(
                taskReminderRetrieveService,
                reminderJobRetrieveService,
                reminderJobOperationService
        );
    }

    @Test
    void should_move_first_pending_job_to_new_date_when_reminder_of_type_exists() {
        TaskReminderDto taskReminderDto = taskReminderDto();
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setReminderJobId(REMINDER_JOB_ID);
        when(taskReminderRetrieveService.retrieveRelated(TASK_ID, TaskReminderType.DUE_DATE)).thenReturn(Optional.of(taskReminderDto));
        when(taskReminderRetrieveService.retrieve(TASK_REMINDER_ID)).thenReturn(taskReminderDto);
        when(reminderJobRetrieveService.findFirstReminderJob(REMINDER_ID, ReminderJobStatus.PENDING)).thenReturn(reminderJobDto);

        taskReminderDateUpdateService.updateTaskReminderWithTypeIfExists(TASK_ID, TaskReminderType.DUE_DATE, NEW_DATE);

        InOrder inOrder = Mockito.inOrder(taskReminderRetrieveService, reminderJobRetrieveService, reminderJobOperationService);
        inOrder.verify(taskReminderRetrieveService).retrieveRelated(TASK_ID, TaskReminderType.DUE_DATE);
        inOrder.verify(taskReminderRetrieveService).retrieve(TASK_REMINDER_ID);
        inOrder.verify(reminderJobRetrieveService).findFirstReminderJob(REMINDER_ID, ReminderJobStatus.PENDING);
        inOrder.verify(reminderJobOperationService).updateDate(REMINDER_JOB_ID, NEW_DATE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_do_nothing_when_task_has_no_reminder_of_type() {
        when(taskReminderRetrieveService.retrieveRelated(TASK_ID, TaskReminderType.ASSIGNED_DATE)).thenReturn(Optional.empty());

        taskReminderDateUpdateService.updateTaskReminderWithTypeIfExists(TASK_ID, TaskReminderType.ASSIGNED_DATE, NEW_DATE);

        verifyNoInteractions(reminderJobRetrieveService, reminderJobOperationService);
    }

    @Test
    void should_not_update_date_when_reminder_has_no_pending_job() {
        TaskReminderDto taskReminderDto = taskReminderDto();
        when(taskReminderRetrieveService.retrieveRelated(TASK_ID, TaskReminderType.DUE_DATE)).thenReturn(Optional.of(taskReminderDto));
        when(taskReminderRetrieveService.retrieve(TASK_REMINDER_ID)).thenReturn(taskReminderDto);
        when(reminderJobRetrieveService.findFirstReminderJob(REMINDER_ID, ReminderJobStatus.PENDING)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskReminderDateUpdateService.updateTaskReminderWithTypeIfExists(TASK_ID, TaskReminderType.DUE_DATE, NEW_DATE))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(reminderJobOperationService);
    }

    private TaskReminderDto taskReminderDto() {
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        taskReminderDto.setTaskReminderId(TASK_REMINDER_ID);
        taskReminderDto.setReminderId(REMINDER_ID);
        return taskReminderDto;
    }
}
