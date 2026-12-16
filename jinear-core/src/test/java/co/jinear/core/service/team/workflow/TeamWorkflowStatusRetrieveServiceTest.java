package co.jinear.core.service.team.workflow;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamWorkflowStatusConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.workflow.GroupedTeamWorkflowStatusListDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.team.TeamWorkflowStatus;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.repository.TeamWorkflowStatusRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class TeamWorkflowStatusRetrieveServiceTest extends BaseTest {

    private static final String STATUS_ID = "status-1";
    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private TeamWorkflowStatusRepository teamWorkflowStatusRepository;
    @Mock
    private TeamWorkflowStatusConverter teamWorkflowStatusConverter;

    private TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;

    @BeforeEach
    void setUp() {
        teamWorkflowStatusRetrieveService = new TeamWorkflowStatusRetrieveService(teamWorkflowStatusRepository, teamWorkflowStatusConverter);
    }

    @Test
    void should_retrieve_status_entity() {
        TeamWorkflowStatus teamWorkflowStatus = new TeamWorkflowStatus();
        when(teamWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.of(teamWorkflowStatus));

        TeamWorkflowStatus result = teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID);

        assertThat(result).isSameAs(teamWorkflowStatus);
    }

    @Test
    void should_throw_exception_when_status_entity_is_not_found() {
        when(teamWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamWorkflowStatusRetrieveService.retrieveEntity(STATUS_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_status() {
        TeamWorkflowStatus teamWorkflowStatus = new TeamWorkflowStatus();
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        when(teamWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.of(teamWorkflowStatus));
        when(teamWorkflowStatusConverter.map(teamWorkflowStatus)).thenReturn(teamWorkflowStatusDto);

        TeamWorkflowStatusDto result = teamWorkflowStatusRetrieveService.retrieve(STATUS_ID);

        assertThat(result).isSameAs(teamWorkflowStatusDto);
    }

    @Test
    void should_throw_exception_when_status_is_not_found() {
        when(teamWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamWorkflowStatusRetrieveService.retrieve(STATUS_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_status_is_not_found() {
        when(teamWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull(STATUS_ID)).thenReturn(Optional.empty());

        Optional<TeamWorkflowStatusDto> result = teamWorkflowStatusRetrieveService.retrieveOptional(STATUS_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_list_all_statuses_of_team_in_order() {
        TeamWorkflowStatus firstStatus = new TeamWorkflowStatus();
        TeamWorkflowStatus secondStatus = new TeamWorkflowStatus();
        TeamWorkflowStatusDto firstStatusDto = new TeamWorkflowStatusDto();
        TeamWorkflowStatusDto secondStatusDto = new TeamWorkflowStatusDto();
        when(teamWorkflowStatusRepository.findAllByTeamIdAndPassiveIdIsNullOrderByOrderAsc(TEAM_ID)).thenReturn(List.of(firstStatus, secondStatus));
        when(teamWorkflowStatusConverter.map(firstStatus)).thenReturn(firstStatusDto);
        when(teamWorkflowStatusConverter.map(secondStatus)).thenReturn(secondStatusDto);

        List<TeamWorkflowStatusDto> result = teamWorkflowStatusRetrieveService.retrieveAll(TEAM_ID);

        assertThat(result).containsExactly(firstStatusDto, secondStatusDto);
    }

    @Test
    void should_group_statuses_by_state_group_and_keep_order_in_group() {
        TeamWorkflowStatus backlogStatus = new TeamWorkflowStatus();
        TeamWorkflowStatus firstStartedStatus = new TeamWorkflowStatus();
        TeamWorkflowStatus secondStartedStatus = new TeamWorkflowStatus();
        TeamWorkflowStatusDto backlogStatusDto = buildStatusDto(TeamWorkflowStateGroup.BACKLOG);
        TeamWorkflowStatusDto firstStartedStatusDto = buildStatusDto(TeamWorkflowStateGroup.STARTED);
        TeamWorkflowStatusDto secondStartedStatusDto = buildStatusDto(TeamWorkflowStateGroup.STARTED);
        when(teamWorkflowStatusRepository.findAllByTeamIdAndPassiveIdIsNullOrderByOrderAsc(TEAM_ID)).thenReturn(List.of(firstStartedStatus, backlogStatus, secondStartedStatus));
        when(teamWorkflowStatusConverter.map(firstStartedStatus)).thenReturn(firstStartedStatusDto);
        when(teamWorkflowStatusConverter.map(backlogStatus)).thenReturn(backlogStatusDto);
        when(teamWorkflowStatusConverter.map(secondStartedStatus)).thenReturn(secondStartedStatusDto);

        GroupedTeamWorkflowStatusListDto result = teamWorkflowStatusRetrieveService.retrieveAllGrouped(TEAM_ID);

        Map<TeamWorkflowStateGroup, List<TeamWorkflowStatusDto>> groupedStatuses = result.getGroupedTeamWorkflowStatuses();
        assertThat(groupedStatuses).containsOnlyKeys(TeamWorkflowStateGroup.BACKLOG, TeamWorkflowStateGroup.STARTED);
        assertThat(groupedStatuses.get(TeamWorkflowStateGroup.BACKLOG)).containsExactly(backlogStatusDto);
        assertThat(groupedStatuses.get(TeamWorkflowStateGroup.STARTED)).containsExactly(firstStartedStatusDto, secondStartedStatusDto);
    }

    @Test
    void should_give_empty_groups_when_team_has_no_status() {
        when(teamWorkflowStatusRepository.findAllByTeamIdAndPassiveIdIsNullOrderByOrderAsc(TEAM_ID)).thenReturn(List.of());

        GroupedTeamWorkflowStatusListDto result = teamWorkflowStatusRetrieveService.retrieveAllGrouped(TEAM_ID);

        assertThat(result.getGroupedTeamWorkflowStatuses()).isEmpty();
    }

    @Test
    void should_list_statuses_from_same_state_group() {
        List<TeamWorkflowStatus> statuses = List.of(new TeamWorkflowStatus());
        when(teamWorkflowStatusRepository.findAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.COMPLETED)).thenReturn(statuses);

        List<TeamWorkflowStatus> result = teamWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.COMPLETED);

        assertThat(result).isSameAs(statuses);
    }

    @Test
    void should_throw_exception_when_state_group_has_no_status() {
        when(teamWorkflowStatusRepository.findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_give_next_order_after_highest_order_in_group() {
        TeamWorkflowStatus lastStatus = new TeamWorkflowStatus();
        lastStatus.setOrder(4);
        when(teamWorkflowStatusRepository.findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(Optional.of(lastStatus));

        int nextOrder = teamWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(TEAM_ID, TeamWorkflowStateGroup.STARTED);

        assertThat(nextOrder).isEqualTo(5);
    }

    @Test
    void should_give_order_zero_for_empty_group() {
        when(teamWorkflowStatusRepository.findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(TEAM_ID, TeamWorkflowStateGroup.STARTED)).thenReturn(Optional.empty());

        int nextOrder = teamWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(TEAM_ID, TeamWorkflowStateGroup.STARTED);

        assertThat(nextOrder).isZero();
    }

    @Test
    void should_count_statuses_in_state_group() {
        when(teamWorkflowStatusRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.CANCELLED)).thenReturn(3L);

        long count = teamWorkflowStatusRetrieveService.teamWorkflowStatusStateGroupCount(WORKSPACE_ID, TEAM_ID, TeamWorkflowStateGroup.CANCELLED);

        assertThat(count).isEqualTo(3L);
    }

    private TeamWorkflowStatusDto buildStatusDto(TeamWorkflowStateGroup workflowStateGroup) {
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        teamWorkflowStatusDto.setWorkflowStateGroup(workflowStateGroup);
        return teamWorkflowStatusDto;
    }
}
