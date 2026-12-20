package co.jinear.core.manager.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.workflow.GroupedTeamWorkflowStatusListDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.request.team.InitializeTeamWorkflowStatusRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusIconAndIconColorChangeRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamWorkflowStatusListingResponse;
import co.jinear.core.model.vo.team.workflow.InitializeTeamWorkflowStatusVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusActivityService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusRetrieveService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamWorkflowStatusManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String OTHER_TEAM_ID = "team-2";
    private static final String STATUS_ID = "status-1";
    private static final String REPLACE_WITH_STATUS_ID = "status-2";
    private static final String ICON_COLOR = "2863d9";
    private static final String INVALID_ICON_COLOR = "blue";
    private static final String INVALID_COLOR_MESSAGE_KEY = "common.error.invalid-color";

    @Mock
    private TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;
    @Mock
    private TeamWorkflowStatusService teamWorkflowStatusService;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TeamAccessValidator teamAccessValidator;
    @Mock
    private ColorValidator colorValidator;
    @Mock
    private TeamWorkflowStatusActivityService teamWorkflowStatusActivityService;

    private TeamWorkflowStatusManager teamWorkflowStatusManager;

    @BeforeEach
    void setUp() {
        teamWorkflowStatusManager = new TeamWorkflowStatusManager(
                teamWorkflowStatusRetrieveService,
                teamWorkflowStatusService,
                teamRetrieveService,
                sessionInfoService,
                teamAccessValidator,
                colorValidator,
                teamWorkflowStatusActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_retrieve_grouped_statuses_after_team_access_check() {
        GroupedTeamWorkflowStatusListDto groupedTeamWorkflowStatusListDto = new GroupedTeamWorkflowStatusListDto();
        when(teamWorkflowStatusRetrieveService.retrieveAllGrouped(TEAM_ID)).thenReturn(groupedTeamWorkflowStatusListDto);

        TeamWorkflowStatusListingResponse response = teamWorkflowStatusManager.retrieveAllFromTeam(TEAM_ID);

        assertThat(response.getGroupedTeamWorkflowStatusListDto()).isSameAs(groupedTeamWorkflowStatusListDto);
        verify(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, TEAM_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_statuses_without_team_access() {
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamWorkflowStatusManager.retrieveAllFromTeam(TEAM_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusRetrieveService);
    }

    @Test
    void should_initialize_status_in_team_and_workspace_of_team_and_initialize_activity() {
        InitializeTeamWorkflowStatusRequest request = new InitializeTeamWorkflowStatusRequest();
        request.setWorkflowStateGroup(TeamWorkflowStateGroup.STARTED);
        request.setName("QA");
        TeamDto teamDto = buildTeam();
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(teamWorkflowStatusService.initializeTeamWorkflowStatus(any(InitializeTeamWorkflowStatusVo.class))).thenReturn(teamWorkflowStatusDto);

        BaseResponse response = teamWorkflowStatusManager.initializeTeamWorkflowStatus(TEAM_ID, request);

        assertThat(response).isNotNull();
        ArgumentCaptor<InitializeTeamWorkflowStatusVo> voCaptor = ArgumentCaptor.forClass(InitializeTeamWorkflowStatusVo.class);
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamWorkflowStatusService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamWorkflowStatusService).initializeTeamWorkflowStatus(voCaptor.capture());
        InitializeTeamWorkflowStatusVo initializeTeamWorkflowStatusVo = voCaptor.getValue();
        assertThat(initializeTeamWorkflowStatusVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(initializeTeamWorkflowStatusVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeTeamWorkflowStatusVo.getWorkflowStateGroup()).isEqualTo(TeamWorkflowStateGroup.STARTED);
        assertThat(initializeTeamWorkflowStatusVo.getName()).isEqualTo("QA");
        verify(teamWorkflowStatusActivityService).initializeTeamWorkflowStatusInitializedActivity(ACCOUNT_ID, SESSION_ID, teamWorkflowStatusDto);
    }

    @Test
    void should_throw_exception_when_initializing_status_without_team_admin_access() {
        InitializeTeamWorkflowStatusRequest request = new InitializeTeamWorkflowStatusRequest();
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamWorkflowStatusManager.initializeTeamWorkflowStatus(TEAM_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamRetrieveService, teamWorkflowStatusService, teamWorkflowStatusActivityService);
    }

    @Test
    void should_remove_status_of_given_team_and_initialize_activity() {
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);

        BaseResponse response = teamWorkflowStatusManager.removeTeamWorkflowStatus(TEAM_ID, STATUS_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamWorkflowStatusService, teamWorkflowStatusActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamWorkflowStatusService).removeTeamWorkflowStatus(STATUS_ID, ACCOUNT_ID);
        inOrder.verify(teamWorkflowStatusActivityService).initializeTeamWorkflowStatusRemovedActivity(ACCOUNT_ID, SESSION_ID, teamWorkflowStatusDto);
    }

    @Test
    void should_compare_team_ids_ignoring_case_when_removing_status() {
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus("TEAM-1");
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);

        teamWorkflowStatusManager.removeTeamWorkflowStatus(TEAM_ID, STATUS_ID);

        verify(teamWorkflowStatusService).removeTeamWorkflowStatus(STATUS_ID, ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_removing_status_of_another_team() {
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(OTHER_TEAM_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);

        assertThatThrownBy(() -> teamWorkflowStatusManager.removeTeamWorkflowStatus(TEAM_ID, STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusService, teamWorkflowStatusActivityService);
    }

    @Test
    void should_throw_exception_when_removing_status_without_team_admin_access() {
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamWorkflowStatusManager.removeTeamWorkflowStatus(TEAM_ID, STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusRetrieveService, teamWorkflowStatusService);
    }

    @Test
    void should_change_name_of_status_of_given_team_and_initialize_activity() {
        TeamWorkflowStatusNameChangeRequest request = new TeamWorkflowStatusNameChangeRequest();
        request.setName("Doing");
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(TEAM_ID);
        TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange = buildStatus(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);
        when(teamWorkflowStatusService.changeTeamWorkflowStatusName(STATUS_ID, "Doing")).thenReturn(teamWorkflowStatusDtoAfterChange);

        BaseResponse response = teamWorkflowStatusManager.changeTeamWorkflowStatusName(TEAM_ID, STATUS_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamWorkflowStatusService, teamWorkflowStatusActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamWorkflowStatusService).changeTeamWorkflowStatusName(STATUS_ID, "Doing");
        inOrder.verify(teamWorkflowStatusActivityService).initializeTeamWorkflowStatusNameChangedActivity(ACCOUNT_ID, SESSION_ID, teamWorkflowStatusDto, teamWorkflowStatusDtoAfterChange);
    }

    @Test
    void should_throw_exception_when_changing_name_of_status_of_another_team() {
        TeamWorkflowStatusNameChangeRequest request = new TeamWorkflowStatusNameChangeRequest();
        request.setName("Doing");
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(OTHER_TEAM_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);

        assertThatThrownBy(() -> teamWorkflowStatusManager.changeTeamWorkflowStatusName(TEAM_ID, STATUS_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusService);
    }

    @Test
    void should_change_icon_and_icon_color_of_status_of_given_team_and_initialize_activities() {
        TeamWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(TEAM_ID);
        TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange = buildStatus(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);
        when(teamWorkflowStatusService.changeTeamWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, ICON_COLOR)).thenReturn(teamWorkflowStatusDtoAfterChange);

        BaseResponse response = teamWorkflowStatusManager.changeTeamWorkflowStatusIconAndIconColor(TEAM_ID, STATUS_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, colorValidator, teamWorkflowStatusService, teamWorkflowStatusActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(colorValidator).validateHexColorIfPresent(ICON_COLOR);
        inOrder.verify(teamWorkflowStatusService).changeTeamWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, ICON_COLOR);
        inOrder.verify(teamWorkflowStatusActivityService).initializeTeamWorkflowStatusIconAndIconColorChangedActivities(ACCOUNT_ID, SESSION_ID, teamWorkflowStatusDto, teamWorkflowStatusDtoAfterChange);
    }

    @Test
    void should_throw_exception_when_changing_icon_and_icon_color_of_status_of_another_team() {
        TeamWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(OTHER_TEAM_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);

        assertThatThrownBy(() -> teamWorkflowStatusManager.changeTeamWorkflowStatusIconAndIconColor(TEAM_ID, STATUS_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusService);
    }

    @Test
    void should_throw_exception_when_changing_icon_and_icon_color_without_team_admin_access() {
        TeamWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamWorkflowStatusManager.changeTeamWorkflowStatusIconAndIconColor(TEAM_ID, STATUS_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusRetrieveService, teamWorkflowStatusService);
    }

    @Test
    void should_throw_exception_when_changing_icon_color_to_an_invalid_color() {
        TeamWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, INVALID_ICON_COLOR);
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(TEAM_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);
        doThrow(new BusinessException(INVALID_COLOR_MESSAGE_KEY)).when(colorValidator).validateHexColorIfPresent(INVALID_ICON_COLOR);

        assertThatThrownBy(() -> teamWorkflowStatusManager.changeTeamWorkflowStatusIconAndIconColor(TEAM_ID, STATUS_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamWorkflowStatusService);
    }

    @Test
    void should_change_order_of_two_statuses_of_given_team_and_initialize_activity() {
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(TEAM_ID);
        teamWorkflowStatusDto.setWorkspaceId(WORKSPACE_ID);
        teamWorkflowStatusDto.setWorkflowStateGroup(TeamWorkflowStateGroup.STARTED);
        TeamWorkflowStatusDto replaceWithTeamWorkflowStatusDto = buildStatus(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);
        when(teamWorkflowStatusRetrieveService.retrieve(REPLACE_WITH_STATUS_ID)).thenReturn(replaceWithTeamWorkflowStatusDto);

        BaseResponse response = teamWorkflowStatusManager.changeOrder(TEAM_ID, STATUS_ID, REPLACE_WITH_STATUS_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamWorkflowStatusService, teamWorkflowStatusActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamWorkflowStatusService).changeTeamWorkflowStatusOrder(STATUS_ID, REPLACE_WITH_STATUS_ID);
        inOrder.verify(teamWorkflowStatusActivityService).initializeTeamWorkflowStatusOrderChangedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED);
    }

    @Test
    void should_throw_exception_when_changing_order_with_status_of_another_team() {
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(TEAM_ID);
        TeamWorkflowStatusDto replaceWithTeamWorkflowStatusDto = buildStatus(OTHER_TEAM_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);
        when(teamWorkflowStatusRetrieveService.retrieve(REPLACE_WITH_STATUS_ID)).thenReturn(replaceWithTeamWorkflowStatusDto);

        assertThatThrownBy(() -> teamWorkflowStatusManager.changeOrder(TEAM_ID, STATUS_ID, REPLACE_WITH_STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusService);
    }

    @Test
    void should_throw_exception_when_changing_order_of_two_statuses_of_another_team() {
        TeamWorkflowStatusDto teamWorkflowStatusDto = buildStatus(OTHER_TEAM_ID);
        TeamWorkflowStatusDto replaceWithTeamWorkflowStatusDto = buildStatus(OTHER_TEAM_ID);
        when(teamWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(teamWorkflowStatusDto);
        when(teamWorkflowStatusRetrieveService.retrieve(REPLACE_WITH_STATUS_ID)).thenReturn(replaceWithTeamWorkflowStatusDto);

        assertThatThrownBy(() -> teamWorkflowStatusManager.changeOrder(TEAM_ID, STATUS_ID, REPLACE_WITH_STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamWorkflowStatusService);
    }

    @Test
    void should_reorder_statuses_in_team_of_given_team_id_and_initialize_activity() {
        List<String> orderedStatusIds = List.of(REPLACE_WITH_STATUS_ID, STATUS_ID);
        TeamWorkflowStatusReorderRequest request = new TeamWorkflowStatusReorderRequest();
        request.setWorkflowStateGroup(TeamWorkflowStateGroup.STARTED);
        request.setOrderedTeamWorkflowStatusIds(orderedStatusIds);
        TeamDto teamDto = buildTeam();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);

        BaseResponse response = teamWorkflowStatusManager.reorder(TEAM_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamWorkflowStatusService, teamWorkflowStatusActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamWorkflowStatusService).reorderTeamWorkflowStatuses(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED, orderedStatusIds);
        inOrder.verify(teamWorkflowStatusActivityService).initializeTeamWorkflowStatusOrderChangedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED);
    }

    @Test
    void should_throw_exception_when_reordering_without_team_admin_access() {
        TeamWorkflowStatusReorderRequest request = new TeamWorkflowStatusReorderRequest();
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> teamWorkflowStatusManager.reorder(TEAM_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamRetrieveService, teamWorkflowStatusService);
    }

    private TeamDto buildTeam() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        return teamDto;
    }

    private TeamWorkflowStatusIconAndIconColorChangeRequest buildIconAndIconColorChangeRequest(AppIconEnumType icon, String iconColor) {
        TeamWorkflowStatusIconAndIconColorChangeRequest request = new TeamWorkflowStatusIconAndIconColorChangeRequest();
        request.setIcon(icon);
        request.setIconColor(iconColor);
        return request;
    }

    private TeamWorkflowStatusDto buildStatus(String teamId) {
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        teamWorkflowStatusDto.setTeamId(teamId);
        return teamWorkflowStatusDto;
    }
}
