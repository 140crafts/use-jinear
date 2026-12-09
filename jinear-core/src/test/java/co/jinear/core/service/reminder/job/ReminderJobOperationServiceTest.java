package co.jinear.core.service.reminder.job;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.ReminderJobConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.entity.reminder.ReminderJob;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.vo.reminder.InitializeReminderJobVo;
import co.jinear.core.repository.reminder.ReminderJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

class ReminderJobOperationServiceTest extends BaseTest {

    private static final String REMINDER_JOB_ID = "job-1";
    private static final String REMINDER_ID = "reminder-1";

    @Mock
    private ReminderJobRepository reminderJobRepository;
    @Mock
    private ReminderJobConverter reminderJobConverter;
    @Mock
    private ReminderJobRetrieveService reminderJobRetrieveService;

    private ReminderJobOperationService reminderJobOperationService;

    @BeforeEach
    void setUp() {
        reminderJobOperationService = new ReminderJobOperationService(reminderJobRepository, reminderJobConverter, reminderJobRetrieveService);
    }

    @Test
    void should_save_converted_job_and_return_its_dto() {
        InitializeReminderJobVo initializeReminderJobVo = new InitializeReminderJobVo();
        ReminderJob reminderJob = new ReminderJob();
        ReminderJob saved = new ReminderJob();
        saved.setReminderJobId(REMINDER_JOB_ID);
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        when(reminderJobConverter.map(initializeReminderJobVo)).thenReturn(reminderJob);
        when(reminderJobRepository.save(reminderJob)).thenReturn(saved);
        when(reminderJobConverter.map(saved)).thenReturn(reminderJobDto);

        ReminderJobDto result = reminderJobOperationService.initializeReminderJob(initializeReminderJobVo);

        assertThat(result).isSameAs(reminderJobDto);
    }

    @Test
    void should_update_status_of_active_job() {
        ReminderJob reminderJob = new ReminderJob();
        reminderJob.setReminderJobId(REMINDER_JOB_ID);
        reminderJob.setReminderJobStatus(ReminderJobStatus.PENDING);
        when(reminderJobRetrieveService.retrieveEntity(REMINDER_JOB_ID)).thenReturn(reminderJob);
        when(reminderJobRepository.save(reminderJob)).thenReturn(reminderJob);

        reminderJobOperationService.updateReminderJobStatus(REMINDER_JOB_ID, ReminderJobStatus.COMPLETED);

        ArgumentCaptor<ReminderJob> captor = ArgumentCaptor.forClass(ReminderJob.class);
        Mockito.verify(reminderJobRepository).save(captor.capture());
        assertThat(captor.getValue().getReminderJobStatus()).isEqualTo(ReminderJobStatus.COMPLETED);
    }

    @Test
    void should_not_save_when_status_of_missing_job_is_updated() {
        when(reminderJobRetrieveService.retrieveEntity(REMINDER_JOB_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> reminderJobOperationService.updateReminderJobStatus(REMINDER_JOB_ID, ReminderJobStatus.COMPLETED))
                .isInstanceOf(NotFoundException.class);

        Mockito.verify(reminderJobRepository, never()).save(Mockito.any());
    }

    @Test
    void should_update_status_of_all_jobs_of_reminder() {
        reminderJobOperationService.updateAllWithReminderId(REMINDER_ID, ReminderJobStatus.CANCELLED);

        Mockito.verify(reminderJobRepository).updateAllWithReminderId(REMINDER_ID, ReminderJobStatus.CANCELLED);
    }

    @Test
    void should_update_date_of_active_job() {
        ZonedDateTime newDate = ZonedDateTime.parse("2027-03-01T09:00:00Z");
        ReminderJob reminderJob = new ReminderJob();
        when(reminderJobRetrieveService.retrieveEntity(REMINDER_JOB_ID)).thenReturn(reminderJob);

        reminderJobOperationService.updateDate(REMINDER_JOB_ID, newDate);

        assertThat(reminderJob.getDate()).isEqualTo(newDate);
        Mockito.verify(reminderJobRepository).save(reminderJob);
    }

    @Test
    void should_not_save_when_date_of_missing_job_is_updated() {
        when(reminderJobRetrieveService.retrieveEntity(REMINDER_JOB_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> reminderJobOperationService.updateDate(REMINDER_JOB_ID, ZonedDateTime.now()))
                .isInstanceOf(NotFoundException.class);

        Mockito.verify(reminderJobRepository, never()).save(Mockito.any());
    }
}
