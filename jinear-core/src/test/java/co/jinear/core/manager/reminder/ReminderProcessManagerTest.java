package co.jinear.core.manager.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.reminder.job.ReminderJobProcessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.Duration;
import java.time.ZonedDateTime;

import static co.jinear.core.system.ReminderUtilities.REMINDER_INTERVAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;

class ReminderProcessManagerTest extends BaseTest {

    @Mock
    private ReminderJobProcessService reminderJobProcessService;

    private ReminderProcessManager reminderProcessManager;

    @BeforeEach
    void setUp() {
        reminderProcessManager = new ReminderProcessManager(reminderJobProcessService);
    }

    @Test
    void should_process_jobs_due_within_the_reminder_interval() {
        ZonedDateTime before = ZonedDateTime.now();

        BaseResponse response = reminderProcessManager.remindUpcomingJobs();

        ZonedDateTime after = ZonedDateTime.now();
        assertThat(response).isNotNull();
        ArgumentCaptor<ZonedDateTime> captor = ArgumentCaptor.forClass(ZonedDateTime.class);
        Mockito.verify(reminderJobProcessService).processAllUpcomingJobs(captor.capture());
        ZonedDateTime futureLimit = captor.getValue();
        assertThat(futureLimit).isBetween(before.plusMinutes(REMINDER_INTERVAL), after.plusMinutes(REMINDER_INTERVAL));
        assertThat(Duration.between(before, futureLimit)).isGreaterThanOrEqualTo(Duration.ofMinutes(REMINDER_INTERVAL));
    }

    @Test
    void should_propagate_exception_when_processing_fails() {
        doThrow(new IllegalStateException()).when(reminderJobProcessService).processAllUpcomingJobs(Mockito.any());

        assertThatThrownBy(() -> reminderProcessManager.remindUpcomingJobs())
                .isInstanceOf(IllegalStateException.class);
    }
}
