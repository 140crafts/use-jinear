package co.jinear.core.service.project;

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
public class ProjectLockService {

    private final LockService lockService;

    @Retryable(includes = LockedException.class, maxRetries = 7, delay = 200, multiplier = 2, maxDelay = 3000)
    public void lockProjectForTaskInitialization(String projectId) {
        log.info("Lock project for task initialization has started for topicId: {}", projectId);
        lockService.lock(projectId, LockSourceType.PROJECT_TASK_INIT);
        log.info("Lock project for task initialization has ended for topicId: {}", projectId);
    }

    public void unlockProjectForTaskInitialization(String projectId) {
        log.info("Unlock project for task initialization has started for topicId: {}", projectId);
        lockService.unlock(projectId, LockSourceType.PROJECT_TASK_INIT);
        log.info("Unlock project for task initialization has ended for topicId: {}", projectId);
    }
}
