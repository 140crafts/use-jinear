package co.jinear.core.service.reminder.job;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.ReminderJobConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.entity.reminder.ReminderJob;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.repository.reminder.ReminderJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReminderJobRetrieveServiceTest extends BaseTest {

    private static final String REMINDER_JOB_ID = "job-1";
    private static final String REMINDER_ID = "reminder-1";
    private static final ZonedDateTime EARLY = ZonedDateTime.parse("2027-03-01T09:00:00Z");
    private static final ZonedDateTime LATE = ZonedDateTime.parse("2027-03-05T09:00:00Z");

    @Mock
    private ReminderJobRepository reminderJobRepository;
    @Mock
    private ReminderJobConverter reminderJobConverter;

    private ReminderJobRetrieveService reminderJobRetrieveService;

    @BeforeEach
    void setUp() {
        reminderJobRetrieveService = new ReminderJobRetrieveService(reminderJobRepository, reminderJobConverter);
    }

    @Test
    void should_retrieve_active_job_as_dto() {
        ReminderJob reminderJob = new ReminderJob();
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        when(reminderJobRepository.findByReminderJobIdAndPassiveIdIsNull(REMINDER_JOB_ID)).thenReturn(Optional.of(reminderJob));
        when(reminderJobConverter.map(reminderJob)).thenReturn(reminderJobDto);

        ReminderJobDto result = reminderJobRetrieveService.retrieve(REMINDER_JOB_ID);

        assertThat(result).isSameAs(reminderJobDto);
    }

    @Test
    void should_throw_exception_when_job_is_not_active() {
        when(reminderJobRepository.findByReminderJobIdAndPassiveIdIsNull(REMINDER_JOB_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reminderJobRetrieveService.retrieve(REMINDER_JOB_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_job_entity() {
        ReminderJob reminderJob = new ReminderJob();
        when(reminderJobRepository.findByReminderJobIdAndPassiveIdIsNull(REMINDER_JOB_ID)).thenReturn(Optional.of(reminderJob));

        ReminderJob result = reminderJobRetrieveService.retrieveEntity(REMINDER_JOB_ID);

        assertThat(result).isSameAs(reminderJob);
    }

    @Test
    void should_throw_exception_when_job_entity_is_not_active() {
        when(reminderJobRepository.findByReminderJobIdAndPassiveIdIsNull(REMINDER_JOB_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reminderJobRetrieveService.retrieveEntity(REMINDER_JOB_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_find_earliest_job_of_reminder_with_status() {
        ReminderJob reminderJob = new ReminderJob();
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        when(reminderJobRepository.findFirstByReminderIdAndReminderJobStatusAndPassiveIdIsNullOrderByDateAsc(REMINDER_ID, ReminderJobStatus.PENDING)).thenReturn(Optional.of(reminderJob));
        when(reminderJobConverter.map(reminderJob)).thenReturn(reminderJobDto);

        ReminderJobDto result = reminderJobRetrieveService.findFirstReminderJob(REMINDER_ID, ReminderJobStatus.PENDING);

        assertThat(result).isSameAs(reminderJobDto);
    }

    @Test
    void should_throw_exception_when_reminder_has_no_job_with_status() {
        when(reminderJobRepository.findFirstByReminderIdAndReminderJobStatusAndPassiveIdIsNullOrderByDateAsc(REMINDER_ID, ReminderJobStatus.PENDING)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reminderJobRetrieveService.findFirstReminderJob(REMINDER_ID, ReminderJobStatus.PENDING))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_map_without_query_when_no_reminder_id_is_given() {
        Map<String, ZonedDateTime> result = reminderJobRetrieveService.retrieveEarliestDates(List.of(), ReminderJobStatus.PENDING);

        assertThat(result).isEmpty();
        verifyNoInteractions(reminderJobRepository);
    }

    @Test
    void should_keep_earliest_date_of_each_reminder() {
        ReminderJob lateJob = job("reminder-a", LATE);
        ReminderJob earlyJob = job("reminder-a", EARLY);
        ReminderJob otherJob = job("reminder-b", LATE);
        when(reminderJobRepository.findAllByReminderIdInAndReminderJobStatusAndPassiveIdIsNull(List.of("reminder-a", "reminder-b"), ReminderJobStatus.PENDING)).thenReturn(List.of(lateJob, earlyJob, otherJob));

        Map<String, ZonedDateTime> result = reminderJobRetrieveService.retrieveEarliestDates(List.of("reminder-a", "reminder-b"), ReminderJobStatus.PENDING);

        assertThat(result).containsEntry("reminder-a", EARLY).containsEntry("reminder-b", LATE).hasSize(2);
    }

    @Test
    void should_report_job_exists_when_count_at_date_is_positive() {
        when(reminderJobRepository.countAllByReminderIdAndDateAndPassiveIdIsNull(REMINDER_ID, EARLY)).thenReturn(1L);

        boolean result = reminderJobRetrieveService.checkIfAnyReminderJobExistsForReminderAtDate(REMINDER_ID, EARLY);

        assertThat(result).isTrue();
    }

    @Test
    void should_report_no_job_when_count_at_date_is_zero() {
        when(reminderJobRepository.countAllByReminderIdAndDateAndPassiveIdIsNull(REMINDER_ID, EARLY)).thenReturn(0L);

        boolean result = reminderJobRetrieveService.checkIfAnyReminderJobExistsForReminderAtDate(REMINDER_ID, EARLY);

        assertThat(result).isFalse();
    }

    private ReminderJob job(String reminderId, ZonedDateTime date) {
        ReminderJob reminderJob = new ReminderJob();
        reminderJob.setReminderId(reminderId);
        reminderJob.setDate(date);
        return reminderJob;
    }
}
