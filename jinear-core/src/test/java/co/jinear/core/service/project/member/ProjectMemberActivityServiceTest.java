package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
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
    private static final String TEAM_ID = "team-1";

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
    void should_create_team_member_added_activity_with_role_as_new_state() {
        TeamMemberDto teamMemberDto = buildTeamMember(ProjectMemberRoleType.ADMIN);

        projectMemberActivityService.initializeProjectMemberAddedActivity(PERFORMED_BY, SESSION_ID, teamMemberDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTeamMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_ADDED, null, "ADMIN");
    }

    @Test
    void should_create_team_member_joined_activity_with_role_as_new_state() {
        TeamMemberDto teamMemberDto = buildTeamMember(ProjectMemberRoleType.MEMBER);

        projectMemberActivityService.initializeProjectMemberJoinedActivity(PERFORMED_BY, SESSION_ID, teamMemberDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTeamMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_JOINED, null, "MEMBER");
    }

    @Test
    void should_create_team_member_left_activity_with_role_as_old_state() {
        TeamMemberDto teamMemberDtoBeforeRemove = buildTeamMember(ProjectMemberRoleType.MEMBER);

        projectMemberActivityService.initializeProjectMemberLeftActivity(PERFORMED_BY, SESSION_ID, teamMemberDtoBeforeRemove);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTeamMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_LEFT, "MEMBER", null);
    }

    @Test
    void should_create_team_member_removed_activity_with_role_as_old_state() {
        TeamMemberDto teamMemberDtoBeforeRemove = buildTeamMember(ProjectMemberRoleType.GUEST);

        projectMemberActivityService.initializeProjectMemberRemovedActivity(PERFORMED_BY, SESSION_ID, teamMemberDtoBeforeRemove);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTeamMemberActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_MEMBER_REMOVED, "GUEST", null);
    }

    @Test
    void should_create_activity_without_state_and_session_id_when_role_and_session_id_are_missing() {
        TeamMemberDto teamMemberDto = buildTeamMember(null);

        projectMemberActivityService.initializeProjectMemberJoinedActivity(MEMBER_ACCOUNT_ID, null, teamMemberDto);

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

    private void assertTeamMemberActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }

    private TeamMemberDto buildTeamMember(ProjectMemberRoleType role) {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamMemberId("team-member-1");
        teamMemberDto.setAccountId(MEMBER_ACCOUNT_ID);
        teamMemberDto.setWorkspaceId(WORKSPACE_ID);
        teamMemberDto.setTeamId(TEAM_ID);
        teamMemberDto.setRole(role);
        return teamMemberDto;
    }
}
