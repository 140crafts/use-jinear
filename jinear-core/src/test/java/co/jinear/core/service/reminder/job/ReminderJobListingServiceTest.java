package co.jinear.core.service.reminder.job;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.ReminderJobConverter;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.entity.reminder.ReminderJob;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.repository.reminder.ReminderJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ReminderJobListingServiceTest extends BaseTest {

    private static final ZonedDateTime BEFORE_DATE = ZonedDateTime.parse("2027-03-01T09:00:00Z");

    @Mock
    private ReminderJobRepository reminderJobRepository;
    @Mock
    private ReminderJobConverter reminderJobConverter;

    private ReminderJobListingService reminderJobListingService;

    @BeforeEach
    void setUp() {
        reminderJobListingService = new ReminderJobListingService(reminderJobRepository, reminderJobConverter);
    }

    @Test
    void should_map_jobs_with_status_before_date_in_repository_order() {
        ReminderJob first = new ReminderJob();
        ReminderJob second = new ReminderJob();
        ReminderJobDto firstDto = new ReminderJobDto();
        ReminderJobDto secondDto = new ReminderJobDto();
        when(reminderJobRepository.findAllByReminderJobStatusAndDateLessThanAndPassiveIdIsNull(ReminderJobStatus.PENDING, BEFORE_DATE)).thenReturn(List.of(first, second));
        when(reminderJobConverter.map(first)).thenReturn(firstDto);
        when(reminderJobConverter.map(second)).thenReturn(secondDto);

        List<ReminderJobDto> result = reminderJobListingService.retrieveAllByReminderJobStatusAndBeforeDate(ReminderJobStatus.PENDING, BEFORE_DATE);

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void should_return_empty_list_when_no_job_is_due() {
        when(reminderJobRepository.findAllByReminderJobStatusAndDateLessThanAndPassiveIdIsNull(ReminderJobStatus.PENDING, BEFORE_DATE)).thenReturn(List.of());

        List<ReminderJobDto> result = reminderJobListingService.retrieveAllByReminderJobStatusAndBeforeDate(ReminderJobStatus.PENDING, BEFORE_DATE);

        assertThat(result).isEmpty();
    }
}
