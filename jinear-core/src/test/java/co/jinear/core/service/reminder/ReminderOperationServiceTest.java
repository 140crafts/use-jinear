package co.jinear.core.service.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.converter.reminder.ReminderJobConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.entity.reminder.Reminder;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.vo.reminder.InitializeReminderJobVo;
import co.jinear.core.model.vo.reminder.ReminderInitializeVo;
import co.jinear.core.repository.reminder.ReminderRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.reminder.job.ReminderJobOperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReminderOperationServiceTest extends BaseTest {

    private static final String REMINDER_ID = "reminder-1";
    private static final String OWNER_ID = "owner-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private ReminderConverter reminderConverter;
    @Mock
    private ReminderJobConverter reminderJobConverter;
    @Mock
    private ReminderRepository reminderRepository;
    @Mock
    private ReminderJobOperationService reminderJobOperationService;
    @Mock
    private PassiveService passiveService;

    private ReminderOperationService reminderOperationService;

    @BeforeEach
    void setUp() {
        reminderOperationService = new ReminderOperationService(
                reminderConverter,
                reminderJobConverter,
                reminderRepository,
                reminderJobOperationService,
                passiveService
        );
    }

    @Test
    void should_save_reminder_and_initialize_its_first_job() {
        ReminderInitializeVo reminderInitializeVo = new ReminderInitializeVo();
        reminderInitializeVo.setInitialRemindDate(ZonedDateTime.parse("2027-03-01T09:00:00Z"));
        Reminder reminder = new Reminder();
        Reminder saved = new Reminder();
        saved.setReminderId(REMINDER_ID);
        InitializeReminderJobVo initializeReminderJobVo = new InitializeReminderJobVo();
        ReminderDto reminderDto = new ReminderDto();
        when(reminderConverter.map(reminderInitializeVo)).thenReturn(reminder);
        when(reminderRepository.save(reminder)).thenReturn(saved);
        when(reminderJobConverter.map(saved, reminderInitializeVo)).thenReturn(initializeReminderJobVo);
        when(reminderConverter.map(saved)).thenReturn(reminderDto);

        ReminderDto result = reminderOperationService.initializeReminder(reminderInitializeVo);

        assertThat(result).isSameAs(reminderDto);
        InOrder inOrder = Mockito.inOrder(reminderRepository, reminderJobConverter, reminderJobOperationService);
        inOrder.verify(reminderRepository).save(reminder);
        inOrder.verify(reminderJobConverter).map(saved, reminderInitializeVo);
        inOrder.verify(reminderJobOperationService).initializeReminderJob(initializeReminderJobVo);
    }

    @Test
    void should_throw_exception_when_initial_remind_date_is_missing() {
        ReminderInitializeVo reminderInitializeVo = new ReminderInitializeVo();

        assertThatThrownBy(() -> reminderOperationService.initializeReminder(reminderInitializeVo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(reminderRepository, reminderJobOperationService);
    }

    @Test
    void should_passivize_reminder_then_cancel_all_its_active_jobs() {
        String result = reminderOperationService.passivizeReminderAndAllActiveJobsWithExistingPassiveId(REMINDER_ID, PASSIVE_ID);

        assertThat(result).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(reminderRepository, reminderJobOperationService);
        inOrder.verify(reminderRepository).updatePassiveId(REMINDER_ID, PASSIVE_ID);
        inOrder.verify(reminderJobOperationService).updateAllWithReminderId(REMINDER_ID, ReminderJobStatus.CANCELLED);
    }

    @Test
    void should_passivize_each_active_reminder_of_owner() {
        Reminder first = new Reminder();
        first.setReminderId("reminder-a");
        Reminder second = new Reminder();
        second.setReminderId("reminder-b");
        when(reminderRepository.findAllByOwnerIdAndPassiveIdIsNull(OWNER_ID)).thenReturn(List.of(first, second));

        reminderOperationService.passivizeReminderAndAllActiveJobsRelatedWithOwner(OWNER_ID, PASSIVE_ID);

        Mockito.verify(reminderRepository).updatePassiveId("reminder-a", PASSIVE_ID);
        Mockito.verify(reminderRepository).updatePassiveId("reminder-b", PASSIVE_ID);
        Mockito.verify(reminderJobOperationService).updateAllWithReminderId("reminder-a", ReminderJobStatus.CANCELLED);
        Mockito.verify(reminderJobOperationService).updateAllWithReminderId("reminder-b", ReminderJobStatus.CANCELLED);
    }

    @Test
    void should_do_nothing_when_owner_has_no_active_reminder() {
        when(reminderRepository.findAllByOwnerIdAndPassiveIdIsNull(OWNER_ID)).thenReturn(List.of());

        reminderOperationService.passivizeReminderAndAllActiveJobsRelatedWithOwner(OWNER_ID, PASSIVE_ID);

        verifyNoInteractions(reminderJobOperationService);
    }
}
