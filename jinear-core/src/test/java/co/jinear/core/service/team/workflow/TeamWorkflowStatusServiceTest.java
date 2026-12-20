package co.jinear.core.service.team.workflow;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamWorkflowStatusConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.team.TeamWorkflowStatus;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.vo.team.workflow.InitializeTeamWorkflowStatusVo;
import co.jinear.core.repository.TeamWorkflowStatusRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamWorkflowStatusServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String STATUS_ID = "status-1";
    private static final String OTHER_STATUS_ID = "status-2";
    private static final String THIRD_STATUS_ID = "status-3";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String ICON_COLOR = "2863d9";

    @Mock
    private TeamWorkflowStatusRepository teamWorkflowStatusRepository;
    @Mock
    private TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;
    @Mock
    private TeamWorkflowStatusLockService teamWorkflowStatusLockService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private TeamWorkflowStatusConverter teamWorkflowStatusConverter;

    private TeamWorkflowStatusService teamWorkflowStatusService;

    @BeforeEach
    void setUp() {
        teamWorkflowStatusService = new TeamWorkflowStatusService(
                teamWorkflowStatusRepository,
                teamWorkflowStatusRetrieveService,
                teamWorkflowStatusLockService,
                passiveService,
                teamWorkflowStatusConverter
        );
    }

    @Test
    void should_save_new_status_with_next_order_inside_lock() {
        InitializeTeamWorkflowStatusVo initializeTeamWorkflowStatusVo = buildInitializeVo();
        TeamWorkflowStatus teamWorkflowStatus = new TeamWorkflowStatus();
        TeamWorkflowStatus savedStatus = new TeamWorkflowStatus();
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        when(teamWorkflowStatusRetrieveService.teamWorkflowStatusStateGroupCount(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(2L);
        when(teamWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(2);
        when(teamWorkflowStatusConverter.map(initializeTeamWorkflowStatusVo)).thenReturn(teamWorkflowStatus);
        when(teamWorkflowStatusRepository.saveAndFlush(teamWorkflowStatus)).thenReturn(savedStatus);
        when(teamWorkflowStatusConverter.map(savedStatus)).thenReturn(teamWorkflowStatusDto);

        TeamWorkflowStatusDto result = teamWorkflowStatusService.initializeTeamWorkflowStatus(initializeTeamWorkflowStatusVo);

        assertThat(result).isSameAs(teamWorkflowStatusDto);
        assertThat(teamWorkflowStatus.getOrder()).isEqualTo(2);
        InOrder inOrder = Mockito.inOrder(teamWorkflowStatusLockService, teamWorkflowStatusRetrieveService, teamWorkflowStatusRepository);
        inOrder.verify(teamWorkflowStatusLockService).lockTeamWorkflow(TEAM_ID);
        inOrder.verify(teamWorkflowStatusRetrieveService).retrieveNextAvailableOrderNo(TEAM_ID, TeamWorkflowStateGroup.STARTED);
        inOrder.verify(teamWorkflowStatusRepository).saveAndFlush(teamWorkflowStatus);
        inOrder.verify(teamWorkflowStatusLockService).unlockTeamWorkflow(TEAM_ID);
    }

    @Test
    void should_refuse_new_status_when_state_group_is_over_limit() {
        InitializeTeamWorkflowStatusVo initializeTeamWorkflowStatusVo = buildInitializeVo();
        when(teamWorkflowStatusRetrieveService.teamWorkflowStatusStateGroupCount(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(101L);

        assertThatThrownBy(() -> teamWorkflowStatusService.initializeTeamWorkflowStatus(initializeTeamWorkflowStatusVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.workflow-status.max-count-exceeded");

        verifyNoInteractions(teamWorkflowStatusLockService, teamWorkflowStatusRepository);
    }

    @Test
    void should_unlock_when_saving_new_status_fails() {
        InitializeTeamWorkflowStatusVo initializeTeamWorkflowStatusVo = buildInitializeVo();
        TeamWorkflowStatus teamWorkflowStatus = new TeamWorkflowStatus();
        when(teamWorkflowStatusRetrieveService.teamWorkflowStatusStateGroupCount(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(0L);
        when(teamWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(0);
        when(teamWorkflowStatusConverter.map(initializeTeamWorkflowStatusVo)).thenReturn(teamWorkflowStatus);
        when(teamWorkflowStatusRepository.saveAndFlush(teamWorkflowStatus)).thenThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> teamWorkflowStatusService.initializeTeamWorkflowStatus(initializeTeamWorkflowStatusVo))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("db down");

        verify(teamWorkflowStatusLockService).unlockTeamWorkflow(TEAM_ID);
    }

    @Test
    void should_passivize_status_and_renumber_rest_of_group_inside_lock() {
        TeamWorkflowStatus removedStatus = buildStatus(STATUS_ID, 1);
        TeamWorkflowStatus firstRemaining = buildStatus(OTHER_STATUS_ID, 0);
        TeamWorkflowStatus secondRemaining = buildStatus(THIRD_STATUS_ID, 2);
        List<TeamWorkflowStatus> remainingStatuses = List.of(firstRemaining, secondRemaining);
        when(teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(removedStatus);
        when(teamWorkflowStatusRetrieveService.teamWorkflowStatusStateGroupCount(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(3L);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);
        when(teamWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(remainingStatuses);

        teamWorkflowStatusService.removeTeamWorkflowStatus(STATUS_ID, ACCOUNT_ID);

        assertThat(removedStatus.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(firstRemaining.getOrder()).isZero();
        assertThat(secondRemaining.getOrder()).isEqualTo(1);
        InOrder inOrder = Mockito.inOrder(teamWorkflowStatusLockService, teamWorkflowStatusRepository);
        inOrder.verify(teamWorkflowStatusLockService).lockTeamWorkflow(TEAM_ID);
        inOrder.verify(teamWorkflowStatusRepository).save(removedStatus);
        inOrder.verify(teamWorkflowStatusRepository).saveAll(remainingStatuses);
        inOrder.verify(teamWorkflowStatusLockService).unlockTeamWorkflow(TEAM_ID);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L})
    void should_refuse_removing_last_status_of_group_and_unlock(long countInGroup) {
        TeamWorkflowStatus removedStatus = buildStatus(STATUS_ID, 0);
        when(teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(removedStatus);
        when(teamWorkflowStatusRetrieveService.teamWorkflowStatusStateGroupCount(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(countInGroup);

        assertThatThrownBy(() -> teamWorkflowStatusService.removeTeamWorkflowStatus(STATUS_ID, ACCOUNT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.workflow-status.cannot-remove-last");

        assertThat(removedStatus.getPassiveId()).isNull();
        verify(teamWorkflowStatusLockService).unlockTeamWorkflow(TEAM_ID);
        verifyNoInteractions(passiveService, teamWorkflowStatusRepository);
    }

    @Test
    void should_swap_orders_of_two_statuses() {
        TeamWorkflowStatus teamWorkflowStatus = buildStatus(STATUS_ID, 0);
        TeamWorkflowStatus replaceWithStatus = buildStatus(OTHER_STATUS_ID, 3);
        when(teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(teamWorkflowStatus);
        when(teamWorkflowStatusRetrieveService.retrieveEntity(OTHER_STATUS_ID)).thenReturn(replaceWithStatus);

        teamWorkflowStatusService.changeTeamWorkflowStatusOrder(STATUS_ID, OTHER_STATUS_ID);

        assertThat(teamWorkflowStatus.getOrder()).isEqualTo(3);
        assertThat(replaceWithStatus.getOrder()).isZero();
        verify(teamWorkflowStatusRepository).save(teamWorkflowStatus);
        verify(teamWorkflowStatusRepository).save(replaceWithStatus);
    }

    @Test
    void should_set_order_from_position_in_submitted_list_inside_lock() {
        TeamWorkflowStatus firstStatus = buildStatus(STATUS_ID, 0);
        TeamWorkflowStatus secondStatus = buildStatus(OTHER_STATUS_ID, 1);
        TeamWorkflowStatus thirdStatus = buildStatus(THIRD_STATUS_ID, 2);
        List<TeamWorkflowStatus> statuses = List.of(firstStatus, secondStatus, thirdStatus);
        when(teamWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(statuses);

        teamWorkflowStatusService.reorderTeamWorkflowStatuses(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED, List.of(THIRD_STATUS_ID, STATUS_ID, OTHER_STATUS_ID));

        assertThat(thirdStatus.getOrder()).isZero();
        assertThat(firstStatus.getOrder()).isEqualTo(1);
        assertThat(secondStatus.getOrder()).isEqualTo(2);
        InOrder inOrder = Mockito.inOrder(teamWorkflowStatusLockService, teamWorkflowStatusRepository);
        inOrder.verify(teamWorkflowStatusLockService).lockTeamWorkflow(TEAM_ID);
        inOrder.verify(teamWorkflowStatusRepository).saveAll(statuses);
        inOrder.verify(teamWorkflowStatusLockService).unlockTeamWorkflow(TEAM_ID);
    }

    @Test
    void should_refuse_reorder_when_submitted_list_misses_a_status() {
        List<TeamWorkflowStatus> statuses = List.of(buildStatus(STATUS_ID, 0), buildStatus(OTHER_STATUS_ID, 1));
        when(teamWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(statuses);

        assertThatThrownBy(() -> teamWorkflowStatusService.reorderTeamWorkflowStatuses(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED, List.of(STATUS_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.workflow-status.reorder-list-mismatch");

        verify(teamWorkflowStatusLockService).unlockTeamWorkflow(TEAM_ID);
        verify(teamWorkflowStatusRepository, never()).saveAll(anyList());
    }

    @Test
    void should_refuse_reorder_when_submitted_list_has_duplicate_ids() {
        List<TeamWorkflowStatus> statuses = List.of(buildStatus(STATUS_ID, 0), buildStatus(OTHER_STATUS_ID, 1));
        when(teamWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(statuses);

        assertThatThrownBy(() -> teamWorkflowStatusService.reorderTeamWorkflowStatuses(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED, List.of(STATUS_ID, OTHER_STATUS_ID, STATUS_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.workflow-status.reorder-list-mismatch");

        verify(teamWorkflowStatusRepository, never()).saveAll(anyList());
    }

    @Test
    void should_refuse_reorder_when_submitted_list_has_status_of_another_group() {
        List<TeamWorkflowStatus> statuses = List.of(buildStatus(STATUS_ID, 0), buildStatus(OTHER_STATUS_ID, 1));
        when(teamWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(statuses);

        assertThatThrownBy(() -> teamWorkflowStatusService.reorderTeamWorkflowStatuses(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.STARTED, List.of(STATUS_ID, THIRD_STATUS_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.workflow-status.reorder-list-mismatch");

        verify(teamWorkflowStatusRepository, never()).saveAll(anyList());
    }

    @Test
    void should_save_new_status_name_and_return_changed_status() {
        TeamWorkflowStatus teamWorkflowStatus = buildStatus(STATUS_ID, 0);
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        when(teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(teamWorkflowStatus);
        when(teamWorkflowStatusConverter.map(teamWorkflowStatus)).thenReturn(teamWorkflowStatusDto);

        TeamWorkflowStatusDto result = teamWorkflowStatusService.changeTeamWorkflowStatusName(STATUS_ID, "In Review");

        assertThat(result).isSameAs(teamWorkflowStatusDto);
        assertThat(teamWorkflowStatus.getName()).isEqualTo("In Review");
        verify(teamWorkflowStatusRepository).save(teamWorkflowStatus);
        verify(teamWorkflowStatusRepository, never()).saveAndFlush(any(TeamWorkflowStatus.class));
    }

    @Test
    void should_save_new_icon_and_icon_color_and_return_changed_status() {
        TeamWorkflowStatus teamWorkflowStatus = buildStatus(STATUS_ID, 0);
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        when(teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(teamWorkflowStatus);
        when(teamWorkflowStatusConverter.map(teamWorkflowStatus)).thenReturn(teamWorkflowStatusDto);

        TeamWorkflowStatusDto result = teamWorkflowStatusService.changeTeamWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, ICON_COLOR);

        assertThat(result).isSameAs(teamWorkflowStatusDto);
        assertThat(teamWorkflowStatus.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(teamWorkflowStatus.getIconColor()).isEqualTo(ICON_COLOR);
        verify(teamWorkflowStatusRepository).save(teamWorkflowStatus);
    }

    @Test
    void should_clear_icon_and_icon_color_when_both_are_null() {
        TeamWorkflowStatus teamWorkflowStatus = buildStatus(STATUS_ID, 0);
        teamWorkflowStatus.setIcon(AppIconEnumType.ROCKET);
        teamWorkflowStatus.setIconColor(ICON_COLOR);
        when(teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(teamWorkflowStatus);

        teamWorkflowStatusService.changeTeamWorkflowStatusIconAndIconColor(STATUS_ID, null, null);

        assertThat(teamWorkflowStatus.getIcon()).isNull();
        assertThat(teamWorkflowStatus.getIconColor()).isNull();
        verify(teamWorkflowStatusRepository).save(teamWorkflowStatus);
    }

    @Test
    void should_save_empty_icon_color_as_null() {
        TeamWorkflowStatus teamWorkflowStatus = buildStatus(STATUS_ID, 0);
        teamWorkflowStatus.setIconColor(ICON_COLOR);
        when(teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID)).thenReturn(teamWorkflowStatus);

        teamWorkflowStatusService.changeTeamWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, "");

        assertThat(teamWorkflowStatus.getIconColor()).isNull();
        verify(teamWorkflowStatusRepository).save(teamWorkflowStatus);
    }

    private InitializeTeamWorkflowStatusVo buildInitializeVo() {
        return new InitializeTeamWorkflowStatusVo(TEAM_ID, WORKSPACE_ID, TeamWorkflowStateGroup.STARTED, "In Progress");
    }

    private TeamWorkflowStatus buildStatus(String teamWorkflowStatusId, int order) {
        TeamWorkflowStatus teamWorkflowStatus = new TeamWorkflowStatus();
        teamWorkflowStatus.setTeamWorkflowStatusId(teamWorkflowStatusId);
        teamWorkflowStatus.setTeamId(TEAM_ID);
        teamWorkflowStatus.setWorkspaceId(WORKSPACE_ID);
        teamWorkflowStatus.setWorkflowStateGroup(TeamWorkflowStateGroup.STARTED);
        teamWorkflowStatus.setName("Status " + teamWorkflowStatusId);
        teamWorkflowStatus.setOrder(order);
        return teamWorkflowStatus;
    }
}
