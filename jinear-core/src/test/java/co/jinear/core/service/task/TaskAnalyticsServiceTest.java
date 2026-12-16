package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskAnalyticNumbersDto;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.vo.task.TaskCountByWorkflowStatusGroupVo;
import co.jinear.core.repository.TaskAnalyticsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskAnalyticsServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final ZonedDateTime RELATIVE_DATE = ZonedDateTime.parse("2026-12-08T09:00:00Z");
    private static final List<TeamWorkflowStateGroup> UNDONE_STATES = List.of(TeamWorkflowStateGroup.BACKLOG, TeamWorkflowStateGroup.NOT_STARTED, TeamWorkflowStateGroup.STARTED);
    private static final List<TeamWorkflowStateGroup> CLOSED_STATES = List.of(TeamWorkflowStateGroup.COMPLETED, TeamWorkflowStateGroup.CANCELLED);
    private static final List<TeamWorkflowStateGroup> ALL_STATES = List.of(TeamWorkflowStateGroup.values());

    @Mock
    private TaskAnalyticsRepository taskAnalyticsRepository;

    private TaskAnalyticsService taskAnalyticsService;

    @BeforeEach
    void setUp() {
        taskAnalyticsService = new TaskAnalyticsService(taskAnalyticsRepository);
    }

    @Test
    void should_count_all_tasks_of_team() {
        when(taskAnalyticsRepository.countAllByTeamId(TEAM_ID)).thenReturn(9L);

        Long count = taskAnalyticsService.countAllByTeamId(TEAM_ID);

        assertThat(count).isEqualTo(9L);
    }

    @Test
    void should_retrieve_max_team_tag_number() {
        when(taskAnalyticsRepository.getMaxTeamTagNo(TEAM_ID)).thenReturn(Optional.of(41L));

        Long maxTeamTagNo = taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID);

        assertThat(maxTeamTagNo).isEqualTo(41L);
    }

    @Test
    void should_retrieve_zero_as_max_team_tag_number_when_team_has_no_task() {
        when(taskAnalyticsRepository.getMaxTeamTagNo(TEAM_ID)).thenReturn(Optional.empty());

        Long maxTeamTagNo = taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID);

        assertThat(maxTeamTagNo).isZero();
    }

    @Test
    void should_retrieve_numbers_with_three_day_sight_and_status_counts_summed_by_group() {
        ZonedDateTime sightEnd = RELATIVE_DATE.plusDays(3);
        List<TaskCountByWorkflowStatusGroupVo> statusGroupCounts = List.of(
                new TaskCountByWorkflowStatusGroupVo(TeamWorkflowStateGroup.BACKLOG, 2L),
                new TaskCountByWorkflowStatusGroupVo(TeamWorkflowStateGroup.STARTED, 1L),
                new TaskCountByWorkflowStatusGroupVo(TeamWorkflowStateGroup.BACKLOG, 3L));
        when(taskAnalyticsRepository.countTasksBeforeDateWithStatus(WORKSPACE_ID, TEAM_ID, UNDONE_STATES, RELATIVE_DATE)).thenReturn(1L);
        when(taskAnalyticsRepository.countTasksWithinDateWithStatus(WORKSPACE_ID, TEAM_ID, UNDONE_STATES, RELATIVE_DATE, sightEnd)).thenReturn(2L);
        when(taskAnalyticsRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, UNDONE_STATES)).thenReturn(6L);
        when(taskAnalyticsRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, CLOSED_STATES)).thenReturn(4L);
        when(taskAnalyticsRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, ALL_STATES)).thenReturn(10L);
        when(taskAnalyticsRepository.countTasksByWorkflowStatusGroups(WORKSPACE_ID, TEAM_ID)).thenReturn(statusGroupCounts);

        TaskAnalyticNumbersDto taskAnalyticNumbersDto = taskAnalyticsService.retrieveNumbers(WORKSPACE_ID, TEAM_ID, RELATIVE_DATE);

        assertThat(taskAnalyticNumbersDto.getMissedDeadlineCount()).isEqualTo(1L);
        assertThat(taskAnalyticNumbersDto.getDeadlineComingUpCount()).isEqualTo(2L);
        assertThat(taskAnalyticNumbersDto.getTotalOpenTaskCount()).isEqualTo(6L);
        assertThat(taskAnalyticNumbersDto.getTotalClosedTaskCount()).isEqualTo(4L);
        assertThat(taskAnalyticNumbersDto.getTotalTaskCount()).isEqualTo(10L);
        assertThat(taskAnalyticNumbersDto.getStatusCounts()).containsExactlyInAnyOrderEntriesOf(Map.of(
                TeamWorkflowStateGroup.BACKLOG, 5L,
                TeamWorkflowStateGroup.STARTED, 1L));
    }

    @Test
    void should_retrieve_empty_status_counts_when_team_has_no_task() {
        when(taskAnalyticsRepository.countTasksByWorkflowStatusGroups(WORKSPACE_ID, TEAM_ID)).thenReturn(List.of());

        TaskAnalyticNumbersDto taskAnalyticNumbersDto = taskAnalyticsService.retrieveNumbers(WORKSPACE_ID, TEAM_ID, RELATIVE_DATE);

        assertThat(taskAnalyticNumbersDto.getStatusCounts()).isEmpty();
    }
}
