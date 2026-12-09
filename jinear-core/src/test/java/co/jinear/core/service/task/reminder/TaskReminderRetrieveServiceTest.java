package co.jinear.core.service.task.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskReminderConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.entity.task.TaskReminder;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.repository.task.TaskReminderRepository;
import co.jinear.core.service.reminder.job.ReminderJobRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReminderRetrieveServiceTest extends BaseTest {

    private static final String TASK_REMINDER_ID = "task-reminder-1";
    private static final String TASK_ID = "task-1";
    private static final String REMINDER_ID = "reminder-1";

    @Mock
    private TaskReminderRepository taskReminderRepository;
    @Mock
    private TaskReminderConverter taskReminderConverter;
    @Mock
    private ReminderJobRetrieveService reminderJobRetrieveService;

    private TaskReminderRetrieveService taskReminderRetrieveService;

    @BeforeEach
    void setUp() {
        taskReminderRetrieveService = new TaskReminderRetrieveService(
                taskReminderRepository,
                taskReminderConverter,
                reminderJobRetrieveService
        );
    }

    @Test
    void should_retrieve_active_task_reminder_as_dto() {
        TaskReminder taskReminder = new TaskReminder();
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        when(taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull(TASK_REMINDER_ID)).thenReturn(Optional.of(taskReminder));
        when(taskReminderConverter.map(taskReminder)).thenReturn(taskReminderDto);

        TaskReminderDto result = taskReminderRetrieveService.retrieve(TASK_REMINDER_ID);

        assertThat(result).isSameAs(taskReminderDto);
    }

    @Test
    void should_throw_exception_when_task_reminder_is_not_active() {
        when(taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull(TASK_REMINDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskReminderRetrieveService.retrieve(TASK_REMINDER_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(taskReminderConverter);
    }

    @Test
    void should_retrieve_active_task_reminder_entity() {
        TaskReminder taskReminder = new TaskReminder();
        when(taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull(TASK_REMINDER_ID)).thenReturn(Optional.of(taskReminder));

        TaskReminder result = taskReminderRetrieveService.retrieveEntity(TASK_REMINDER_ID);

        assertThat(result).isSameAs(taskReminder);
    }

    @Test
    void should_throw_exception_when_task_reminder_entity_is_not_active() {
        when(taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull(TASK_REMINDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskReminderRetrieveService.retrieveEntity(TASK_REMINDER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_related_task_reminder_by_type() {
        TaskReminder taskReminder = new TaskReminder();
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        when(taskReminderRepository.findFirstByTaskIdAndTaskReminderTypeAndPassiveIdIsNull(TASK_ID, TaskReminderType.DUE_DATE)).thenReturn(Optional.of(taskReminder));
        when(taskReminderConverter.map(taskReminder)).thenReturn(taskReminderDto);

        Optional<TaskReminderDto> result = taskReminderRetrieveService.retrieveRelated(TASK_ID, TaskReminderType.DUE_DATE);

        assertThat(result).containsSame(taskReminderDto);
    }

    @Test
    void should_return_empty_when_task_has_no_related_reminder_of_type() {
        when(taskReminderRepository.findFirstByTaskIdAndTaskReminderTypeAndPassiveIdIsNull(TASK_ID, TaskReminderType.DUE_DATE)).thenReturn(Optional.empty());

        Optional<TaskReminderDto> result = taskReminderRetrieveService.retrieveRelated(TASK_ID, TaskReminderType.DUE_DATE);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_reminder_entities_with_related_task() {
        TaskReminder taskReminder = new TaskReminder();
        when(taskReminderRepository.findAllByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(List.of(taskReminder));

        List<TaskReminder> result = taskReminderRetrieveService.retrieveReminderEntitiesWithRelatedTask(TASK_ID);

        assertThat(result).containsExactly(taskReminder);
    }

    @Test
    void should_retrieve_all_reminders_of_task_as_dto_in_repository_order() {
        TaskReminder first = new TaskReminder();
        TaskReminder second = new TaskReminder();
        TaskReminderDto firstDto = new TaskReminderDto();
        TaskReminderDto secondDto = new TaskReminderDto();
        when(taskReminderRepository.findAllByTaskIdAndPassiveIdIsNullOrderByCreatedDateAsc(TASK_ID)).thenReturn(List.of(first, second));
        when(taskReminderConverter.map(first)).thenReturn(firstDto);
        when(taskReminderConverter.map(second)).thenReturn(secondDto);

        List<TaskReminderDto> result = taskReminderRetrieveService.retrieveAllWithRelatedTask(TASK_ID);

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void should_report_related_reminder_exists_when_one_is_present() {
        when(taskReminderRepository.findFirstByTaskIdAndTaskReminderTypeAndPassiveIdIsNull(TASK_ID, TaskReminderType.ASSIGNED_DATE)).thenReturn(Optional.of(new TaskReminder()));
        when(taskReminderConverter.map(Mockito.any(TaskReminder.class))).thenReturn(new TaskReminderDto());

        boolean result = taskReminderRetrieveService.hasAnyRelated(TASK_ID, TaskReminderType.ASSIGNED_DATE);

        assertThat(result).isTrue();
    }

    @Test
    void should_report_no_related_reminder_when_none_is_present() {
        when(taskReminderRepository.findFirstByTaskIdAndTaskReminderTypeAndPassiveIdIsNull(TASK_ID, TaskReminderType.ASSIGNED_DATE)).thenReturn(Optional.empty());

        boolean result = taskReminderRetrieveService.hasAnyRelated(TASK_ID, TaskReminderType.ASSIGNED_DATE);

        assertThat(result).isFalse();
    }

    @Test
    void should_retrieve_first_pending_job_of_reminder_of_task_reminder() {
        TaskReminder taskReminder = new TaskReminder();
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        taskReminderDto.setReminderId(REMINDER_ID);
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        when(taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull(TASK_REMINDER_ID)).thenReturn(Optional.of(taskReminder));
        when(taskReminderConverter.map(taskReminder)).thenReturn(taskReminderDto);
        when(reminderJobRetrieveService.findFirstReminderJob(REMINDER_ID, ReminderJobStatus.PENDING)).thenReturn(reminderJobDto);

        ReminderJobDto result = taskReminderRetrieveService.retrieveNextPendingReminderJob(TASK_REMINDER_ID);

        assertThat(result).isSameAs(reminderJobDto);
        InOrder inOrder = Mockito.inOrder(taskReminderRepository, reminderJobRetrieveService);
        inOrder.verify(taskReminderRepository).findByTaskReminderIdAndPassiveIdIsNull(TASK_REMINDER_ID);
        inOrder.verify(reminderJobRetrieveService).findFirstReminderJob(REMINDER_ID, ReminderJobStatus.PENDING);
    }

    @Test
    void should_throw_exception_when_next_job_of_unknown_task_reminder_is_asked() {
        when(taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull(TASK_REMINDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskReminderRetrieveService.retrieveNextPendingReminderJob(TASK_REMINDER_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(reminderJobRetrieveService);
    }

    @Test
    void should_retrieve_task_reminder_by_task_id_and_reminder_id() {
        TaskReminder taskReminder = new TaskReminder();
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        when(taskReminderRepository.findByTaskIdAndReminderIdAndPassiveIdIsNull(TASK_ID, REMINDER_ID)).thenReturn(Optional.of(taskReminder));
        when(taskReminderConverter.map(taskReminder)).thenReturn(taskReminderDto);

        Optional<TaskReminderDto> result = taskReminderRetrieveService.retrieveByTaskIdAndReminderIdOptional(TASK_ID, REMINDER_ID);

        assertThat(result).containsSame(taskReminderDto);
    }

    @Test
    void should_return_empty_when_task_reminder_by_task_id_and_reminder_id_is_not_active() {
        when(taskReminderRepository.findByTaskIdAndReminderIdAndPassiveIdIsNull(TASK_ID, REMINDER_ID)).thenReturn(Optional.empty());

        Optional<TaskReminderDto> result = taskReminderRetrieveService.retrieveByTaskIdAndReminderIdOptional(TASK_ID, REMINDER_ID);

        assertThat(result).isEmpty();
    }
}
