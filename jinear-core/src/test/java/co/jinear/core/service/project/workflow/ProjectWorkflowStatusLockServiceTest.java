package co.jinear.core.service.project.workflow;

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

class ProjectWorkflowStatusLockServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";

    @Mock
    private LockService lockService;

    private ProjectWorkflowStatusLockService projectWorkflowStatusLockService;

    @BeforeEach
    void setUp() {
        projectWorkflowStatusLockService = new ProjectWorkflowStatusLockService(lockService);
    }

    @Test
    void should_lock_project_with_workflow_status_source() {
        projectWorkflowStatusLockService.lockProjectWorkflow(PROJECT_ID);

        verify(lockService).lock(PROJECT_ID, LockSourceType.PROJECT_WORKFLOW_STATUS);
    }

    @Test
    void should_pass_locked_exception_to_caller_without_proxy() {
        doThrow(new LockedException(LockSourceType.PROJECT_WORKFLOW_STATUS, PROJECT_ID)).when(lockService).lock(PROJECT_ID, LockSourceType.PROJECT_WORKFLOW_STATUS);

        assertThatThrownBy(() -> projectWorkflowStatusLockService.lockProjectWorkflow(PROJECT_ID))
                .isInstanceOf(LockedException.class);
    }

    @Test
    void should_unlock_project_with_workflow_status_source() {
        projectWorkflowStatusLockService.unlockProjectWorkflow(PROJECT_ID);

        verify(lockService).unlock(PROJECT_ID, LockSourceType.PROJECT_WORKFLOW_STATUS);
    }
}
