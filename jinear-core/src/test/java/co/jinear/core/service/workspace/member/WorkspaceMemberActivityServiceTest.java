package co.jinear.core.service.workspace.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

class WorkspaceMemberActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String MEMBER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private WorkspaceMemberActivityService workspaceMemberActivityService;

    @BeforeEach
    void setUp() {
        workspaceMemberActivityService = new WorkspaceMemberActivityService(workspaceActivityService);
    }

    @Test
    void should_create_workspace_member_joined_activity_with_role_as_new_state() {
        workspaceMemberActivityService.initializeWorkspaceMemberJoinedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, MEMBER_ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertWorkspaceMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.WORKSPACE_MEMBER_JOINED, MEMBER_ACCOUNT_ID, null, "MEMBER");
    }

    @Test
    void should_create_workspace_member_joined_activity_without_state_and_session_id_when_role_and_session_id_are_missing() {
        workspaceMemberActivityService.initializeWorkspaceMemberJoinedActivity(MEMBER_ACCOUNT_ID, null, WORKSPACE_ID, MEMBER_ACCOUNT_ID, null);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(WorkspaceActivityType.WORKSPACE_MEMBER_JOINED);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isNull();
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(workspaceActivityCreateVo.getNewState()).isNull();
    }

    @Test
    void should_create_workspace_member_left_activity_with_role_as_old_state() {
        workspaceMemberActivityService.initializeWorkspaceMemberLeftActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, MEMBER_ACCOUNT_ID, WorkspaceAccountRoleType.ADMIN);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertWorkspaceMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.WORKSPACE_MEMBER_LEFT, MEMBER_ACCOUNT_ID, "ADMIN", null);
    }

    @Test
    void should_create_workspace_member_removed_activity_with_role_as_old_state() {
        workspaceMemberActivityService.initializeWorkspaceMemberRemovedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, MEMBER_ACCOUNT_ID, WorkspaceAccountRoleType.GUEST);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertWorkspaceMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.WORKSPACE_MEMBER_REMOVED, MEMBER_ACCOUNT_ID, "GUEST", null);
    }

    @Test
    void should_create_workspace_ownership_transferred_activity_with_old_and_new_owner_account_ids() {
        workspaceMemberActivityService.initializeWorkspaceOwnershipTransferredActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, PERFORMED_BY, MEMBER_ACCOUNT_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertWorkspaceMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.WORKSPACE_OWNERSHIP_TRANSFERRED, MEMBER_ACCOUNT_ID, PERFORMED_BY, MEMBER_ACCOUNT_ID);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertWorkspaceMemberActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String relatedObjectId, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isNull();
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(relatedObjectId);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }
}
