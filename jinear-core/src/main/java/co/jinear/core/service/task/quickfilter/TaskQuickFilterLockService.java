package co.jinear.core.service.task.quickfilter;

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
public class TaskQuickFilterLockService {

    private final LockService lockService;

    @Retryable(includes = LockedException.class, maxRetries = 7, delay = 200, multiplier = 2, maxDelay = 3000)
    public void lockQuickFiltersOfProject(String projectId) {
        log.info("Lock task quick filters of project has started. projectId: {}", projectId);
        lockService.lock(projectId, LockSourceType.TASK_QUICK_FILTERS_OF_PROJECT);
    }

    public void unlockQuickFiltersOfProject(String projectId) {
        log.info("Unlock task quick filters of project has started. projectId: {}", projectId);
        lockService.unlock(projectId, LockSourceType.TASK_QUICK_FILTERS_OF_PROJECT);
    }
}
