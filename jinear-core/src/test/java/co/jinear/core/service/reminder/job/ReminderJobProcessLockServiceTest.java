package co.jinear.core.service.reminder.job;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

class ReminderJobProcessLockServiceTest extends BaseTest {

    private static final String KEY = "reminder-batch";

    @Mock
    private LockService lockService;

    private ReminderJobProcessLockService reminderJobProcessLockService;

    @BeforeEach
    void setUp() {
        reminderJobProcessLockService = new ReminderJobProcessLockService(lockService);
    }

    @Test
    void should_lock_batch_key_with_reminder_job_process_source() {
        reminderJobProcessLockService.lockReminderJobProcessing();

        Mockito.verify(lockService).lock(KEY, LockSourceType.REMINDER_JOB_PROCESS);
        Mockito.verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_unlock_batch_key_with_reminder_job_process_source() {
        reminderJobProcessLockService.unlockReminderJobProcessing();

        Mockito.verify(lockService).unlock(KEY, LockSourceType.REMINDER_JOB_PROCESS);
        Mockito.verifyNoMoreInteractions(lockService);
    }
}
