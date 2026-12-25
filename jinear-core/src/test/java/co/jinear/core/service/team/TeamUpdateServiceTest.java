package co.jinear.core.service.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.repository.TeamRepository;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.validator.team.TeamValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamUpdateServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String CURRENT_NAME = "Core";
    private static final String NEW_NAME = "Platform";

    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;
    @Mock
    private TeamValidator teamValidator;

    private TeamUpdateService teamUpdateService;

    private Team team;

    @BeforeEach
    void setUp() {
        teamUpdateService = new TeamUpdateService(teamRetrieveService, teamRepository, taskFtsRefreshService, teamValidator);
        team = new Team();
        team.setTeamId(TEAM_ID);
        team.setWorkspaceId(WORKSPACE_ID);
        team.setName(CURRENT_NAME);
        team.setTaskVisibility(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        team.setTeamState(TeamStateType.ACTIVE);
    }

    @Test
    void should_save_task_visibility_and_mark_search_index_dirty() {
        when(teamRetrieveService.retrieveEntity(TEAM_ID)).thenReturn(team);

        teamUpdateService.updateTeamTaskVisibilityType(TEAM_ID, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThat(team.getTaskVisibility()).isEqualTo(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        InOrder inOrder = Mockito.inOrder(teamRepository, taskFtsRefreshService);
        inOrder.verify(teamRepository).save(team);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_validate_and_save_new_name_and_mark_search_index_dirty() {
        when(teamRetrieveService.retrieveEntity(TEAM_ID)).thenReturn(team);

        teamUpdateService.updateTeamName(TEAM_ID, NEW_NAME);

        assertThat(team.getName()).isEqualTo(NEW_NAME);
        InOrder inOrder = Mockito.inOrder(teamValidator, teamRepository, taskFtsRefreshService);
        inOrder.verify(teamValidator).validateTeamNameIsNotUsedInWorkspace(NEW_NAME, WORKSPACE_ID);
        inOrder.verify(teamRepository).save(team);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_do_nothing_when_name_is_not_changed() {
        when(teamRetrieveService.retrieveEntity(TEAM_ID)).thenReturn(team);

        teamUpdateService.updateTeamName(TEAM_ID, CURRENT_NAME);

        verifyNoInteractions(teamValidator, teamRepository, taskFtsRefreshService);
    }

    @Test
    void should_keep_old_name_when_new_name_is_taken() {
        when(teamRetrieveService.retrieveEntity(TEAM_ID)).thenReturn(team);
        doThrow(new BusinessException("workspace.team.team-name-is-taken")).when(teamValidator).validateTeamNameIsNotUsedInWorkspace(NEW_NAME, WORKSPACE_ID);

        assertThatThrownBy(() -> teamUpdateService.updateTeamName(TEAM_ID, NEW_NAME))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.team-name-is-taken");

        assertThat(team.getName()).isEqualTo(CURRENT_NAME);
        verify(teamRepository, never()).save(any(Team.class));
        verifyNoInteractions(taskFtsRefreshService);
    }

    @Test
    void should_save_team_state_without_marking_search_index_dirty() {
        when(teamRetrieveService.retrieveEntity(TEAM_ID)).thenReturn(team);

        teamUpdateService.updateTeamState(TEAM_ID, TeamStateType.ARCHIVED);

        assertThat(team.getTeamState()).isEqualTo(TeamStateType.ARCHIVED);
        verify(teamRepository).save(team);
        verifyNoInteractions(taskFtsRefreshService);
    }
}
