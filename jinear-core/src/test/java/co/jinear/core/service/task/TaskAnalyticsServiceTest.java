package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskAnalyticNumbersDto;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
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
    private static final List<ProjectWorkflowStateGroup> UNDONE_STATES = List.of(ProjectWorkflowStateGroup.BACKLOG, ProjectWorkflowStateGroup.NOT_STARTED, ProjectWorkflowStateGroup.STARTED);
    private static final List<ProjectWorkflowStateGroup> CLOSED_STATES = List.of(ProjectWorkflowStateGroup.COMPLETED, ProjectWorkflowStateGroup.CANCELLED);
    private static final List<ProjectWorkflowStateGroup> ALL_STATES = List.of(ProjectWorkflowStateGroup.values());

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

        Long maxTeamTagNo = taskAnalyticsService.retrieveMaxProjectTagNo(TEAM_ID);

        assertThat(maxTeamTagNo).isEqualTo(41L);
    }

    @Test
    void should_retrieve_zero_as_max_team_tag_number_when_team_has_no_task() {
        when(taskAnalyticsRepository.getMaxTeamTagNo(TEAM_ID)).thenReturn(Optional.empty());

        Long maxTeamTagNo = taskAnalyticsService.retrieveMaxProjectTagNo(TEAM_ID);

        assertThat(maxTeamTagNo).isZero();
    }

    @Test
    void should_retrieve_numbers_with_three_day_sight_and_status_counts_summed_by_group() {
        ZonedDateTime sightEnd = RELATIVE_DATE.plusDays(3);
        List<TaskCountByWorkflowStatusGroupVo> statusGroupCounts = List.of(
                new TaskCountByWorkflowStatusGroupVo(ProjectWorkflowStateGroup.BACKLOG, 2L),
                new TaskCountByWorkflowStatusGroupVo(ProjectWorkflowStateGroup.STARTED, 1L),
                new TaskCountByWorkflowStatusGroupVo(ProjectWorkflowStateGroup.BACKLOG, 3L));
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
                ProjectWorkflowStateGroup.BACKLOG, 5L,
                ProjectWorkflowStateGroup.STARTED, 1L));
    }

    @Test
    void should_retrieve_empty_status_counts_when_team_has_no_task() {
        when(taskAnalyticsRepository.countTasksByWorkflowStatusGroups(WORKSPACE_ID, TEAM_ID)).thenReturn(List.of());

        TaskAnalyticNumbersDto taskAnalyticNumbersDto = taskAnalyticsService.retrieveNumbers(WORKSPACE_ID, TEAM_ID, RELATIVE_DATE);

        assertThat(taskAnalyticNumbersDto.getStatusCounts()).isEmpty();
    }
}
