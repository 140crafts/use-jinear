package co.jinear.core.service.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class TeamLockServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";

    @Mock
    private LockService lockService;

    private TeamLockService teamLockService;

    @BeforeEach
    void setUp() {
        teamLockService = new TeamLockService(lockService);
    }

    @Test
    void should_lock_team_with_task_init_source() {
        teamLockService.lockTeamForTaskInitialization(TEAM_ID);

        verify(lockService).lock(TEAM_ID, LockSourceType.TEAM_TASK_INIT);
    }

    @Test
    void should_pass_locked_exception_to_caller_without_proxy() {
        doThrow(new LockedException(LockSourceType.TEAM_TASK_INIT, TEAM_ID)).when(lockService).lock(TEAM_ID, LockSourceType.TEAM_TASK_INIT);

        assertThatThrownBy(() -> teamLockService.lockTeamForTaskInitialization(TEAM_ID))
                .isInstanceOf(LockedException.class);
    }

    @Test
    void should_unlock_team_with_task_init_source() {
        teamLockService.unlockTeamForTaskInitialization(TEAM_ID);

        verify(lockService).unlock(TEAM_ID, LockSourceType.TEAM_TASK_INIT);
    }
}
