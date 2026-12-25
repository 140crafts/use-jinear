package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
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

class ProjectMemberActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String MEMBER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private ProjectMemberActivityService projectMemberActivityService;

    @BeforeEach
    void setUp() {
        projectMemberActivityService = new ProjectMemberActivityService(workspaceActivityService);
    }

    @Test
    void should_create_project_member_added_activity_with_role_as_new_state() {
        ProjectMemberDto projectMemberDto = buildProjectMember(ProjectMemberRoleType.ADMIN);

        projectMemberActivityService.initializeProjectMemberAddedActivity(PERFORMED_BY, SESSION_ID, projectMemberDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_ADDED, null, "ADMIN");
    }

    @Test
    void should_create_project_member_joined_activity_with_role_as_new_state() {
        ProjectMemberDto projectMemberDto = buildProjectMember(ProjectMemberRoleType.MEMBER);

        projectMemberActivityService.initializeProjectMemberJoinedActivity(PERFORMED_BY, SESSION_ID, projectMemberDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_JOINED, null, "MEMBER");
    }

    @Test
    void should_create_project_member_left_activity_with_role_as_old_state() {
        ProjectMemberDto projectMemberDtoBeforeRemove = buildProjectMember(ProjectMemberRoleType.MEMBER);

        projectMemberActivityService.initializeProjectMemberLeftActivity(PERFORMED_BY, SESSION_ID, projectMemberDtoBeforeRemove);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_LEFT, "MEMBER", null);
    }

    @Test
    void should_create_project_member_removed_activity_with_role_as_old_state() {
        ProjectMemberDto projectMemberDtoBeforeRemove = buildProjectMember(ProjectMemberRoleType.GUEST);

        projectMemberActivityService.initializeProjectMemberRemovedActivity(PERFORMED_BY, SESSION_ID, projectMemberDtoBeforeRemove);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_REMOVED, "GUEST", null);
    }

    @Test
    void should_create_activity_without_state_and_session_id_when_role_and_session_id_are_missing() {
        ProjectMemberDto projectMemberDto = buildProjectMember(null);

        projectMemberActivityService.initializeProjectMemberJoinedActivity(MEMBER_ACCOUNT_ID, null, projectMemberDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(WorkspaceActivityType.PROJECT_MEMBER_JOINED);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isNull();
        assertThat(workspaceActivityCreateVo.getOldState()).isNull();
        assertThat(workspaceActivityCreateVo.getNewState()).isNull();
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertProjectMemberActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }

    private ProjectMemberDto buildProjectMember(ProjectMemberRoleType role) {
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setProjectMemberId("project-member-1");
        projectMemberDto.setAccountId(MEMBER_ACCOUNT_ID);
        projectMemberDto.setWorkspaceId(WORKSPACE_ID);
        projectMemberDto.setProjectId(PROJECT_ID);
        projectMemberDto.setRole(role);
        return projectMemberDto;
    }
}
