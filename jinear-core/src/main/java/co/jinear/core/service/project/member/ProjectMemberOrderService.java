package co.jinear.core.service.project.member;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberOrderService {

    private final ProjectMemberOrderOperationService projectMemberOrderOperationService;
    private final ProjectMemberLockService projectMemberLockService;

    public void changeOrder(String accountId, String projectId, Integer newOrder) {
        projectMemberLockService.lockMembershipOrdersOfAccount(accountId);
        try {
            projectMemberOrderOperationService.changeOrder(accountId, projectId, newOrder);
        } finally {
            projectMemberLockService.unlockMembershipOrdersOfAccount(accountId);
        }
    }
}
