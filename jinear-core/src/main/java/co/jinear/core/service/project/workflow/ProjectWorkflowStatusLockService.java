package co.jinear.core.service.project.workflow;

import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectWorkflowStatusLockService {
    private final LockService lockService;

    @Retryable(includes = LockedException.class, maxRetries = 7, delay = 200, multiplier = 2, maxDelay = 3000)
    public void lockProjectWorkflow(String projectId) {
        log.info("Lock project workflow status has started for projectId: {}", projectId);
        lockService.lock(projectId, LockSourceType.PROJECT_WORKFLOW_STATUS);
        log.info("Lock project workflow status  has ended for projectId: {}", projectId);
    }

    public void unlockProjectWorkflow(String projectId) {
        log.info("Unlock project workflow status  has started for projectId: {}", projectId);
        lockService.unlock(projectId, LockSourceType.PROJECT_WORKFLOW_STATUS);
        log.info("Unlock project workflow status  has ended for projectId: {}", projectId);
    }
}
