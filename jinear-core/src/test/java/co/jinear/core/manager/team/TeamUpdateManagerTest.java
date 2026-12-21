package co.jinear.core.manager.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.request.team.TeamNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.TeamActivityService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.TeamUpdateService;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamUpdateManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TEAM_ID = "team-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TeamAccessValidator teamAccessValidator;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private TeamUpdateService teamUpdateService;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private TeamActivityService teamActivityService;

    private TeamUpdateManager teamUpdateManager;

    @BeforeEach
    void setUp() {
        teamUpdateManager = new TeamUpdateManager(sessionInfoService, teamAccessValidator, workspaceTierValidator, teamUpdateService, teamRetrieveService, teamActivityService);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_update_task_visibility_after_admin_and_tier_checks_and_initialize_activity_with_team_before_update() {
        TeamDto teamDtoBeforeUpdate = new TeamDto();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDtoBeforeUpdate);

        BaseResponse response = teamUpdateManager.updateTeamTaskVisibilityType(TEAM_ID, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, workspaceTierValidator, teamRetrieveService, teamUpdateService, teamActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(workspaceTierValidator).validateTeamsWorkspaceHasAdvancedTeamTaskVisibilityTypesAccess(TEAM_ID);
        inOrder.verify(teamRetrieveService).retrieveTeam(TEAM_ID);
        inOrder.verify(teamUpdateService).updateTeamTaskVisibilityType(TEAM_ID, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        inOrder.verify(teamActivityService).initializeTeamTaskVisibilityTypeChangedActivity(ACCOUNT_ID, SESSION_ID, teamDtoBeforeUpdate, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
    }

    @Test
    void should_throw_exception_when_updating_task_visibility_without_team_admin_access() {
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamUpdateManager.updateTeamTaskVisibilityType(TEAM_ID, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceTierValidator, teamUpdateService, teamActivityService);
    }

    @Test
    void should_throw_exception_when_workspace_tier_has_no_restricted_task_visibility() {
        doThrow(new WorkspaceExceedsTierLimitsException()).when(workspaceTierValidator).validateTeamsWorkspaceHasAdvancedTeamTaskVisibilityTypesAccess(TEAM_ID);

        assertThatThrownBy(() -> teamUpdateManager.updateTeamTaskVisibilityType(TEAM_ID, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);

        verifyNoInteractions(teamUpdateService, teamActivityService);
    }

    @Test
    void should_update_team_state_after_admin_check_and_initialize_activity_with_team_before_update() {
        TeamDto teamDtoBeforeUpdate = new TeamDto();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDtoBeforeUpdate);

        BaseResponse response = teamUpdateManager.updateTeamState(TEAM_ID, TeamStateType.ARCHIVED);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamRetrieveService, teamUpdateService, teamActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamRetrieveService).retrieveTeam(TEAM_ID);
        inOrder.verify(teamUpdateService).updateTeamState(TEAM_ID, TeamStateType.ARCHIVED);
        inOrder.verify(teamActivityService).initializeTeamStateChangedActivity(ACCOUNT_ID, SESSION_ID, teamDtoBeforeUpdate, TeamStateType.ARCHIVED);
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_throw_exception_when_updating_team_state_without_team_admin_access() {
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamUpdateManager.updateTeamState(TEAM_ID, TeamStateType.ACTIVE))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamUpdateService, teamActivityService);
    }

    @Test
    void should_update_team_name_after_admin_check() {
        TeamNameUpdateRequest request = new TeamNameUpdateRequest();
        request.setName("Renamed Team");

        BaseResponse response = teamUpdateManager.updateTeamName(TEAM_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamUpdateService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamUpdateService).updateTeamName(TEAM_ID, "Renamed Team");
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_throw_exception_when_updating_team_name_without_team_admin_access() {
        TeamNameUpdateRequest request = new TeamNameUpdateRequest();
        request.setName("Renamed Team");
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamUpdateManager.updateTeamName(TEAM_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamUpdateService);
    }
}
