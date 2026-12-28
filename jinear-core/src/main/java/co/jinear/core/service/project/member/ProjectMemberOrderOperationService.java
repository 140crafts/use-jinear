package co.jinear.core.service.project.member;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.repository.ProjectMemberRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberOrderOperationService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;

    @Transactional
    public void changeOrder(String accountId, String projectId, Integer newOrder) {
        ProjectMember projectMember = projectMemberRetrieveService.retrieveEntity(accountId, projectId);
        String workspaceId = projectMember.getWorkspaceId();
        Integer currentOrder = projectMember.getOrder();
        log.info("Change project membership order has started. accountId: {}, projectId: {}, currentOrder: {}, newOrder: {}", accountId, projectId, currentOrder, newOrder);
        validateOrderInRange(accountId, workspaceId, newOrder);
        if (newOrder > currentOrder) {
            projectMemberRepository.updateOrderDownward(accountId, workspaceId, currentOrder, newOrder);
        } else if (newOrder < currentOrder) {
            projectMemberRepository.updateOrderUpward(accountId, workspaceId, currentOrder, newOrder);
        }
        projectMemberRepository.updateOrder(projectMember.getProjectMemberId(), newOrder);
    }

    private void validateOrderInRange(String accountId, String workspaceId, Integer newOrder) {
        Integer lastOrder = projectMemberRetrieveService.retrieveLastOrder(accountId, workspaceId);
        boolean inRange = newOrder >= 0 && newOrder <= lastOrder;
        if (!inRange) {
            throw new BusinessException("workspace.project.membership-order-out-of-range", lastOrder, newOrder);
        }
    }
}
