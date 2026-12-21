package co.jinear.core.service.workspace.member;

import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceMemberActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeWorkspaceMemberJoinedActivity(String performedBy, String performedBySessionId, String workspaceId, String memberAccountId, WorkspaceAccountRoleType role) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, workspaceId, memberAccountId);
        vo.setType(WorkspaceActivityType.WORKSPACE_MEMBER_JOINED);
        retrieveRoleName(role).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeWorkspaceMemberLeftActivity(String performedBy, String performedBySessionId, String workspaceId, String memberAccountId, WorkspaceAccountRoleType roleBeforeLeave) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, workspaceId, memberAccountId);
        vo.setType(WorkspaceActivityType.WORKSPACE_MEMBER_LEFT);
        retrieveRoleName(roleBeforeLeave).ifPresent(vo::setOldState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeWorkspaceMemberRemovedActivity(String performedBy, String performedBySessionId, String workspaceId, String memberAccountId, WorkspaceAccountRoleType roleBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, workspaceId, memberAccountId);
        vo.setType(WorkspaceActivityType.WORKSPACE_MEMBER_REMOVED);
        retrieveRoleName(roleBeforeRemove).ifPresent(vo::setOldState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeWorkspaceOwnershipTransferredActivity(String performedBy, String performedBySessionId, String workspaceId, String ownerAccountIdBeforeTransfer, String ownerAccountIdAfterTransfer) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, workspaceId, ownerAccountIdAfterTransfer);
        vo.setType(WorkspaceActivityType.WORKSPACE_OWNERSHIP_TRANSFERRED);
        vo.setOldState(ownerAccountIdBeforeTransfer);
        vo.setNewState(ownerAccountIdAfterTransfer);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private Optional<String> retrieveRoleName(WorkspaceAccountRoleType role) {
        return Optional.ofNullable(role).map(WorkspaceAccountRoleType::name);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, String workspaceId, String relatedAccountId) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(workspaceId)
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(relatedAccountId)
                .build();
    }
}
