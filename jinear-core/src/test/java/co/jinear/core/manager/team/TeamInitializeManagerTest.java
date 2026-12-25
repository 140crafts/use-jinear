package co.jinear.core.manager.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.response.team.TeamResponse;
import co.jinear.core.model.vo.team.TeamInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.TeamActivityService;
import co.jinear.core.service.team.TeamInitializeService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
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

class TeamInitializeManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private TeamInitializeService teamInitializeService;
    @Mock
    private TeamInitializeVoConverter teamInitializeVoConverter;
    @Mock
    private TeamActivityService teamActivityService;

    private TeamInitializeManager teamInitializeManager;

    @BeforeEach
    void setUp() {
        teamInitializeManager = new TeamInitializeManager(
                sessionInfoService,
                workspaceValidator,
                workspaceTierValidator,
                teamInitializeService,
                teamInitializeVoConverter,
                teamActivityService
        );
    }

    @Test
    void should_initialize_team_visible_to_all_members_without_tier_check_and_initialize_activity() {
        TeamInitializeRequest request = buildRequest(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        TeamInitializeVo teamInitializeVo = new TeamInitializeVo();
        TeamDto teamDto = new TeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamInitializeVoConverter.map(request, ACCOUNT_ID)).thenReturn(teamInitializeVo);
        when(teamInitializeService.initializeTeam(teamInitializeVo)).thenReturn(teamDto);

        TeamResponse response = teamInitializeManager.initializeTeam(request);

        assertThat(response.getTeamDto()).isSameAs(teamDto);
        Mockito.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        Mockito.verify(teamActivityService).initializeTeamInitializedActivity(ACCOUNT_ID, SESSION_ID, teamDto);
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_check_tier_before_initializing_team_with_restricted_task_visibility() {
        TeamInitializeRequest request = buildRequest(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamInitializeVo teamInitializeVo = new TeamInitializeVo();
        TeamDto teamDto = new TeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamInitializeVoConverter.map(request, ACCOUNT_ID)).thenReturn(teamInitializeVo);
        when(teamInitializeService.initializeTeam(teamInitializeVo)).thenReturn(teamDto);

        TeamResponse response = teamInitializeManager.initializeTeam(request);

        assertThat(response.getTeamDto()).isSameAs(teamDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, workspaceTierValidator, teamInitializeService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceTierValidator).validateWorkspaceHasAdvancedTeamTaskVisibilityTypesAccess(WORKSPACE_ID);
        inOrder.verify(teamInitializeService).initializeTeam(teamInitializeVo);
    }

    @Test
    void should_throw_exception_when_workspace_tier_has_no_restricted_task_visibility() {
        TeamInitializeRequest request = buildRequest(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new WorkspaceExceedsTierLimitsException()).when(workspaceTierValidator).validateWorkspaceHasAdvancedTeamTaskVisibilityTypesAccess(WORKSPACE_ID);

        assertThatThrownBy(() -> teamInitializeManager.initializeTeam(request))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);

        verifyNoInteractions(teamInitializeVoConverter, teamInitializeService, teamActivityService);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        TeamInitializeRequest request = buildRequest(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> teamInitializeManager.initializeTeam(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceTierValidator, teamInitializeVoConverter, teamInitializeService, teamActivityService);
    }

    private TeamInitializeRequest buildRequest(TeamTaskVisibilityType taskVisibility) {
        TeamInitializeRequest request = new TeamInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setName("Design Ops");
        request.setTag("DSG");
        request.setUsername("design-ops");
        request.setTaskVisibility(taskVisibility);
        return request;
    }
}
