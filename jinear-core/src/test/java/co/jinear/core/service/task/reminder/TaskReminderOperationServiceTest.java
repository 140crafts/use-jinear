package co.jinear.core.service.task.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.TaskReminder;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.vo.reminder.ReminderInitializeVo;
import co.jinear.core.model.vo.task.InitializeTaskRemindersVo;
import co.jinear.core.repository.task.TaskReminderRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.reminder.ReminderOperationService;
import co.jinear.core.service.task.TaskRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReminderOperationServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String OWNER_ID = "owner-1";
    private static final String TASK_REMINDER_ID = "task-reminder-1";
    private static final String REMINDER_ID = "reminder-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final ZonedDateTime ASSIGNED_DATE = ZonedDateTime.parse("2027-03-01T09:00:00Z");
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2027-03-05T09:00:00Z");
    private static final ZonedDateTime SPECIFIC_DATE = ZonedDateTime.parse("2027-03-03T09:00:00Z");

    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private ReminderOperationService reminderOperationService;
    @Mock
    private TaskReminderRepository taskReminderRepository;
    @Mock
    private TaskReminderRetrieveService taskReminderRetrieveService;
    @Mock
    private PassiveService passiveService;

    private TaskReminderOperationService taskReminderOperationService;

    @BeforeEach
    void setUp() {
        taskReminderOperationService = new TaskReminderOperationService(
                taskRetrieveService,
                reminderOperationService,
                taskReminderRepository,
                taskReminderRetrieveService,
                passiveService
        );
    }

    @Test
    void should_initialize_assigned_date_reminder_with_the_assigned_date_of_task() {
        InitializeTaskRemindersVo vo = vo();
        vo.setBeforeAssignedDate(true);
        stubTask(ASSIGNED_DATE, DUE_DATE);
        ReminderDto reminderDto = stubReminderInitialization("reminder-assigned");
        stubSavedTaskReminder();

        List<ReminderDto> result = taskReminderOperationService.initializeTaskReminders(vo);

        assertThat(result).containsExactly(reminderDto);
        ArgumentCaptor<ReminderInitializeVo> reminderCaptor = ArgumentCaptor.forClass(ReminderInitializeVo.class);
        Mockito.verify(reminderOperationService).initializeReminder(reminderCaptor.capture());
        ReminderInitializeVo reminderInitializeVo = reminderCaptor.getValue();
        assertThat(reminderInitializeVo.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(reminderInitializeVo.getRelatedObjectId()).isEqualTo(TASK_ID);
        assertThat(reminderInitializeVo.getType()).isEqualTo(ReminderType.TASK);
        assertThat(reminderInitializeVo.getRepeatType()).isEqualTo(RepeatType.NONE);
        assertThat(reminderInitializeVo.getInitialRemindDate()).isEqualTo(ASSIGNED_DATE);
        ArgumentCaptor<TaskReminder> taskReminderCaptor = ArgumentCaptor.forClass(TaskReminder.class);
        Mockito.verify(taskReminderRepository).save(taskReminderCaptor.capture());
        assertThat(taskReminderCaptor.getValue().getTaskReminderType()).isEqualTo(TaskReminderType.ASSIGNED_DATE);
        assertThat(taskReminderCaptor.getValue().getReminderId()).isEqualTo("reminder-assigned");
        assertThat(taskReminderCaptor.getValue().getTaskId()).isEqualTo(TASK_ID);
    }

    @Test
    void should_initialize_due_date_reminder_with_the_due_date_of_task() {
        InitializeTaskRemindersVo vo = vo();
        vo.setBeforeDueDate(true);
        stubTask(ASSIGNED_DATE, DUE_DATE);
        stubReminderInitialization("reminder-due");
        stubSavedTaskReminder();

        List<ReminderDto> result = taskReminderOperationService.initializeTaskReminders(vo);

        assertThat(result).hasSize(1);
        ArgumentCaptor<ReminderInitializeVo> reminderCaptor = ArgumentCaptor.forClass(ReminderInitializeVo.class);
        Mockito.verify(reminderOperationService).initializeReminder(reminderCaptor.capture());
        assertThat(reminderCaptor.getValue().getInitialRemindDate()).isEqualTo(DUE_DATE);
        ArgumentCaptor<TaskReminder> taskReminderCaptor = ArgumentCaptor.forClass(TaskReminder.class);
        Mockito.verify(taskReminderRepository).save(taskReminderCaptor.capture());
        assertThat(taskReminderCaptor.getValue().getTaskReminderType()).isEqualTo(TaskReminderType.DUE_DATE);
    }

    @Test
    void should_initialize_specific_date_reminder_with_repeat_settings_of_request() {
        InitializeTaskRemindersVo vo = vo();
        vo.setSpecificRemindDate(SPECIFIC_DATE);
        vo.setSpecificRemindDateRepeatType(RepeatType.WEEKLY);
        vo.setSpecificRemindRepeatStart(SPECIFIC_DATE);
        vo.setSpecificRemindRepeatEnd(DUE_DATE);
        stubTask(null, null);
        stubReminderInitialization("reminder-specific");
        stubSavedTaskReminder();

        List<ReminderDto> result = taskReminderOperationService.initializeTaskReminders(vo);

        assertThat(result).hasSize(1);
        ArgumentCaptor<ReminderInitializeVo> reminderCaptor = ArgumentCaptor.forClass(ReminderInitializeVo.class);
        Mockito.verify(reminderOperationService).initializeReminder(reminderCaptor.capture());
        ReminderInitializeVo reminderInitializeVo = reminderCaptor.getValue();
        assertThat(reminderInitializeVo.getRepeatType()).isEqualTo(RepeatType.WEEKLY);
        assertThat(reminderInitializeVo.getInitialRemindDate()).isEqualTo(SPECIFIC_DATE);
        assertThat(reminderInitializeVo.getRepeatStart()).isEqualTo(SPECIFIC_DATE);
        assertThat(reminderInitializeVo.getRepeatEnd()).isEqualTo(DUE_DATE);
        ArgumentCaptor<TaskReminder> taskReminderCaptor = ArgumentCaptor.forClass(TaskReminder.class);
        Mockito.verify(taskReminderRepository).save(taskReminderCaptor.capture());
        assertThat(taskReminderCaptor.getValue().getTaskReminderType()).isEqualTo(TaskReminderType.SPECIFIC_DATE);
    }

    @Test
    void should_initialize_all_three_reminders_when_all_are_asked_and_none_exists() {
        InitializeTaskRemindersVo vo = vo();
        vo.setBeforeAssignedDate(true);
        vo.setBeforeDueDate(true);
        vo.setSpecificRemindDate(SPECIFIC_DATE);
        stubTask(ASSIGNED_DATE, DUE_DATE);
        stubReminderInitialization("reminder-any");
        stubSavedTaskReminder();

        List<ReminderDto> result = taskReminderOperationService.initializeTaskReminders(vo);

        assertThat(result).hasSize(3);
        Mockito.verify(taskReminderRepository, Mockito.times(3)).save(Mockito.any(TaskReminder.class));
    }

    @Test
    void should_skip_assigned_date_reminder_when_one_exists_already() {
        InitializeTaskRemindersVo vo = vo();
        vo.setBeforeAssignedDate(true);
        vo.setBeforeDueDate(true);
        stubTask(ASSIGNED_DATE, DUE_DATE);
        when(taskReminderRetrieveService.hasAnyRelated(TASK_ID, TaskReminderType.ASSIGNED_DATE)).thenReturn(true);
        when(taskReminderRetrieveService.hasAnyRelated(TASK_ID, TaskReminderType.DUE_DATE)).thenReturn(false);
        stubReminderInitialization("reminder-due");
        stubSavedTaskReminder();

        List<ReminderDto> result = taskReminderOperationService.initializeTaskReminders(vo);

        assertThat(result).hasSize(1);
        ArgumentCaptor<TaskReminder> taskReminderCaptor = ArgumentCaptor.forClass(TaskReminder.class);
        Mockito.verify(taskReminderRepository).save(taskReminderCaptor.capture());
        assertThat(taskReminderCaptor.getValue().getTaskReminderType()).isEqualTo(TaskReminderType.DUE_DATE);
    }

    @Test
    void should_throw_exception_when_assigned_date_reminder_is_asked_but_task_has_no_assigned_date() {
        InitializeTaskRemindersVo vo = vo();
        vo.setBeforeAssignedDate(true);
        stubTask(null, DUE_DATE);

        assertThatThrownBy(() -> taskReminderOperationService.initializeTaskReminders(vo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(reminderOperationService, taskReminderRepository);
    }

    @Test
    void should_throw_exception_when_due_date_reminder_is_asked_but_task_has_no_due_date() {
        InitializeTaskRemindersVo vo = vo();
        vo.setBeforeDueDate(true);
        stubTask(ASSIGNED_DATE, null);

        assertThatThrownBy(() -> taskReminderOperationService.initializeTaskReminders(vo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(reminderOperationService, taskReminderRepository);
    }

    @Test
    void should_throw_exception_when_nothing_is_asked() {
        InitializeTaskRemindersVo vo = vo();
        stubTask(ASSIGNED_DATE, DUE_DATE);

        assertThatThrownBy(() -> taskReminderOperationService.initializeTaskReminders(vo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(reminderOperationService, taskReminderRepository);
    }

    @Test
    void should_ignore_false_flags() {
        InitializeTaskRemindersVo vo = vo();
        vo.setBeforeAssignedDate(false);
        vo.setBeforeDueDate(false);
        stubTask(ASSIGNED_DATE, DUE_DATE);

        assertThatThrownBy(() -> taskReminderOperationService.initializeTaskReminders(vo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(reminderOperationService);
    }

    @Test
    void should_passivize_task_reminder_then_reminder_and_its_jobs_with_same_passive_id() {
        TaskReminder taskReminder = new TaskReminder();
        taskReminder.setTaskReminderId(TASK_REMINDER_ID);
        taskReminder.setReminderId(REMINDER_ID);
        when(taskReminderRetrieveService.retrieveEntity(TASK_REMINDER_ID)).thenReturn(taskReminder);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        taskReminderOperationService.passivizeTaskReminder(TASK_REMINDER_ID);

        assertThat(taskReminder.getPassiveId()).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(taskReminderRepository, reminderOperationService);
        inOrder.verify(taskReminderRepository).save(taskReminder);
        inOrder.verify(reminderOperationService).passivizeReminderAndAllActiveJobsWithExistingPassiveId(REMINDER_ID, PASSIVE_ID);
    }

    @Test
    void should_passivize_all_reminders_of_task_with_one_passive_id() {
        TaskReminder first = new TaskReminder();
        TaskReminder second = new TaskReminder();
        when(taskReminderRetrieveService.retrieveReminderEntitiesWithRelatedTask(TASK_ID)).thenReturn(List.of(first, second));
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String result = taskReminderOperationService.passivizeAllWithRelatedTask(TASK_ID);

        assertThat(result).isEqualTo(PASSIVE_ID);
        assertThat(first.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(second.getPassiveId()).isEqualTo(PASSIVE_ID);
        Mockito.verify(taskReminderRepository).saveAll(List.of(first, second));
        Mockito.verify(passiveService, Mockito.times(1)).createUserActionPassive();
    }

    @Test
    void should_return_null_and_create_no_passive_when_task_has_no_reminders() {
        when(taskReminderRetrieveService.retrieveReminderEntitiesWithRelatedTask(TASK_ID)).thenReturn(List.of());

        String result = taskReminderOperationService.passivizeAllWithRelatedTask(TASK_ID);

        assertThat(result).isNull();
        verifyNoInteractions(passiveService, taskReminderRepository);
    }

    private InitializeTaskRemindersVo vo() {
        InitializeTaskRemindersVo vo = new InitializeTaskRemindersVo();
        vo.setTaskId(TASK_ID);
        vo.setOwnerId(OWNER_ID);
        return vo;
    }

    private void stubTask(ZonedDateTime assignedDate, ZonedDateTime dueDate) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setAssignedDate(assignedDate);
        taskDto.setDueDate(dueDate);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
    }

    private ReminderDto stubReminderInitialization(String reminderId) {
        ReminderDto reminderDto = new ReminderDto();
        reminderDto.setReminderId(reminderId);
        reminderDto.setRelatedObjectId(TASK_ID);
        when(reminderOperationService.initializeReminder(Mockito.any(ReminderInitializeVo.class))).thenReturn(reminderDto);
        return reminderDto;
    }

    private void stubSavedTaskReminder() {
        TaskReminder saved = new TaskReminder();
        saved.setTaskReminderId(TASK_REMINDER_ID);
        when(taskReminderRepository.save(Mockito.any(TaskReminder.class))).thenReturn(saved);
    }
}
