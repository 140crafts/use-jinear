package co.jinear.core.service.reminder.job;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import co.jinear.core.service.reminder.process.strategy.ReminderJobProcessStrategy;
import co.jinear.core.service.reminder.process.strategy.ReminderJobProcessStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

class ReminderJobProcessServiceTest extends BaseTest {

    private static final ZonedDateTime BEFORE_DATE = ZonedDateTime.parse("2027-03-01T09:00:00Z");

    @Mock
    private ReminderJobListingService reminderJobListingService;
    @Mock
    private ReminderJobProcessStrategyFactory reminderJobProcessStrategyFactory;
    @Mock
    private ReminderJobProcessLockService reminderJobProcessLockService;
    @Mock
    private ReminderJobProcessStrategy reminderJobProcessStrategy;

    private ReminderJobProcessService reminderJobProcessService;

    @BeforeEach
    void setUp() {
        reminderJobProcessService = new ReminderJobProcessService(
                reminderJobListingService,
                reminderJobProcessStrategyFactory,
                reminderJobProcessLockService
        );
    }

    @Test
    void should_lock_process_each_pending_job_and_unlock() {
        ReminderJobDto first = job("job-1");
        ReminderJobDto second = job("job-2");
        when(reminderJobListingService.retrieveAllByReminderJobStatusAndBeforeDate(ReminderJobStatus.PENDING, BEFORE_DATE)).thenReturn(List.of(first, second));
        when(reminderJobProcessStrategyFactory.getStrategy(ReminderType.TASK)).thenReturn(reminderJobProcessStrategy);

        reminderJobProcessService.processAllUpcomingJobs(BEFORE_DATE);

        InOrder inOrder = Mockito.inOrder(reminderJobProcessLockService, reminderJobProcessStrategy);
        inOrder.verify(reminderJobProcessLockService).lockReminderJobProcessing();
        inOrder.verify(reminderJobProcessStrategy).process(first);
        inOrder.verify(reminderJobProcessStrategy).process(second);
        inOrder.verify(reminderJobProcessLockService).unlockReminderJobProcessing();
    }

    @Test
    void should_continue_with_next_job_when_a_job_fails() {
        ReminderJobDto first = job("job-1");
        ReminderJobDto second = job("job-2");
        when(reminderJobListingService.retrieveAllByReminderJobStatusAndBeforeDate(ReminderJobStatus.PENDING, BEFORE_DATE)).thenReturn(List.of(first, second));
        when(reminderJobProcessStrategyFactory.getStrategy(ReminderType.TASK)).thenReturn(reminderJobProcessStrategy);
        doThrow(new IllegalStateException()).when(reminderJobProcessStrategy).process(first);

        reminderJobProcessService.processAllUpcomingJobs(BEFORE_DATE);

        Mockito.verify(reminderJobProcessStrategy).process(second);
        Mockito.verify(reminderJobProcessLockService).unlockReminderJobProcessing();
    }

    @Test
    void should_continue_when_no_strategy_exists_for_the_type() {
        ReminderJobDto first = job("job-1");
        when(reminderJobListingService.retrieveAllByReminderJobStatusAndBeforeDate(ReminderJobStatus.PENDING, BEFORE_DATE)).thenReturn(List.of(first));
        when(reminderJobProcessStrategyFactory.getStrategy(ReminderType.TASK)).thenThrow(new BusinessException());

        reminderJobProcessService.processAllUpcomingJobs(BEFORE_DATE);

        Mockito.verify(reminderJobProcessStrategy, never()).process(Mockito.any());
        Mockito.verify(reminderJobProcessLockService).unlockReminderJobProcessing();
    }

    @Test
    void should_unlock_when_listing_fails() {
        when(reminderJobListingService.retrieveAllByReminderJobStatusAndBeforeDate(ReminderJobStatus.PENDING, BEFORE_DATE)).thenThrow(new IllegalStateException());

        assertThatThrownBy(() -> reminderJobProcessService.processAllUpcomingJobs(BEFORE_DATE))
                .isInstanceOf(IllegalStateException.class);

        Mockito.verify(reminderJobProcessLockService).unlockReminderJobProcessing();
    }

    @Test
    void should_not_unlock_when_lock_is_not_acquired() {
        doThrow(new IllegalStateException()).when(reminderJobProcessLockService).lockReminderJobProcessing();

        assertThatThrownBy(() -> reminderJobProcessService.processAllUpcomingJobs(BEFORE_DATE))
                .isInstanceOf(IllegalStateException.class);

        Mockito.verify(reminderJobProcessLockService, never()).unlockReminderJobProcessing();
        Mockito.verifyNoInteractions(reminderJobListingService);
    }

    private ReminderJobDto job(String reminderJobId) {
        ReminderDto reminderDto = new ReminderDto();
        reminderDto.setType(ReminderType.TASK);
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setReminderJobId(reminderJobId);
        reminderJobDto.setReminder(reminderDto);
        return reminderJobDto;
    }
}
