package co.jinear.core.service.project.member;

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
public class ProjectMemberLockService {

    private final LockService lockService;

    @Retryable(includes = LockedException.class, maxRetries = 7, delay = 200, multiplier = 2, maxDelay = 3000)
    public void lockMembershipOrdersOfAccount(String accountId) {
        log.info("Lock membership orders of account has started. accountId: {}", accountId);
        lockService.lock(accountId, LockSourceType.PROJECT_MEMBERSHIP_ORDERS_OF_ACCOUNT);
    }

    public void unlockMembershipOrdersOfAccount(String accountId) {
        log.info("Unlock membership orders of account has started. accountId: {}", accountId);
        lockService.unlock(accountId, LockSourceType.PROJECT_MEMBERSHIP_ORDERS_OF_ACCOUNT);
    }
}
