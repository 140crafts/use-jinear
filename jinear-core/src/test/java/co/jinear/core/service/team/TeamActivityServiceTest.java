package co.jinear.core.service.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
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
import static org.mockito.Mockito.verifyNoInteractions;

class TeamActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private TeamActivityService teamActivityService;

    @BeforeEach
    void setUp() {
        teamActivityService = new TeamActivityService(workspaceActivityService);
    }

    @Test
    void should_create_team_initialized_activity_with_name_as_new_state() {
        TeamDto teamDto = buildTeam(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, TeamStateType.ACTIVE);

        teamActivityService.initializeTeamInitializedActivity(PERFORMED_BY, SESSION_ID, teamDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTeamActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_INITIALIZED, null, "Design Ops");
    }

    @Test
    void should_create_team_task_visibility_type_changed_activity_when_type_is_different() {
        TeamDto teamDtoBeforeUpdate = buildTeam(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, TeamStateType.ACTIVE);

        teamActivityService.initializeTeamTaskVisibilityTypeChangedActivity(PERFORMED_BY, SESSION_ID, teamDtoBeforeUpdate, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTeamActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_TASK_VISIBILITY_TYPE_CHANGED, "VISIBLE_TO_ALL_PROJECT_MEMBERS", "OWNER_ASSIGNEE_AND_ADMINS");
    }

    @Test
    void should_not_create_activity_when_task_visibility_type_is_the_same() {
        TeamDto teamDtoBeforeUpdate = buildTeam(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, TeamStateType.ACTIVE);

        teamActivityService.initializeTeamTaskVisibilityTypeChangedActivity(PERFORMED_BY, SESSION_ID, teamDtoBeforeUpdate, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_team_state_changed_activity_when_state_is_different() {
        TeamDto teamDtoBeforeUpdate = buildTeam(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, TeamStateType.ACTIVE);

        teamActivityService.initializeTeamStateChangedActivity(PERFORMED_BY, SESSION_ID, teamDtoBeforeUpdate, TeamStateType.ARCHIVED);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTeamActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_STATE_CHANGED, "ACTIVE", "ARCHIVED");
    }

    @Test
    void should_not_create_activity_when_team_state_is_the_same() {
        TeamDto teamDtoBeforeUpdate = buildTeam(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, TeamStateType.ARCHIVED);

        teamActivityService.initializeTeamStateChangedActivity(PERFORMED_BY, SESSION_ID, teamDtoBeforeUpdate, TeamStateType.ARCHIVED);

        verifyNoInteractions(workspaceActivityService);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertTeamActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(TEAM_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }

    private TeamDto buildTeam(TeamTaskVisibilityType taskVisibility, TeamStateType teamState) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        teamDto.setName("Design Ops");
        teamDto.setTaskVisibility(taskVisibility);
        teamDto.setTeamState(teamState);
        return teamDto;
    }
}
