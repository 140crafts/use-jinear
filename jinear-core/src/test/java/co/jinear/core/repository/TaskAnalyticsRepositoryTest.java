package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.task.TaskCountByWorkflowStatusGroupVo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_repository_revert.sql")
class TaskAnalyticsRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-task-workspace";
    private static final String TEAM_ID = "jpa-task-team-open";
    private static final List<ProjectWorkflowStateGroup> OPEN_STATE_GROUPS = List.of(ProjectWorkflowStateGroup.BACKLOG, ProjectWorkflowStateGroup.STARTED);

    @Autowired
    private TaskAnalyticsRepository taskAnalyticsRepository;

    @Test
    void should_retrieve_max_team_tag_no_including_deleted_tasks() {
        Optional<Long> maxTeamTagNo = taskAnalyticsRepository.getMaxTeamTagNo(TEAM_ID);
        Optional<Long> maxTeamTagNoOfEmptyTeam = taskAnalyticsRepository.getMaxTeamTagNo("jpa-task-team-empty");

        assertThat(maxTeamTagNo).contains(5L);
        assertThat(maxTeamTagNoOfEmptyTeam).isEmpty();
    }

    @Test
    void should_count_active_tasks_of_state_groups_assigned_or_due_before_date() {
        ZonedDateTime beforeDate = atLocalTime(2026, 1, 10);

        Long count = taskAnalyticsRepository.countTasksBeforeDateWithStatus(WORKSPACE_ID, TEAM_ID, OPEN_STATE_GROUPS, beforeDate);

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void should_count_active_tasks_of_state_groups_assigned_or_due_within_dates() {
        ZonedDateTime firstWeekStart = atLocalTime(2026, 1, 4);
        ZonedDateTime firstWeekEnd = atLocalTime(2026, 1, 10);
        ZonedDateTime laterStart = atLocalTime(2026, 1, 15);
        ZonedDateTime laterEnd = atLocalTime(2026, 1, 25);

        Long firstWeekCount = taskAnalyticsRepository.countTasksWithinDateWithStatus(WORKSPACE_ID, TEAM_ID, OPEN_STATE_GROUPS, firstWeekStart, firstWeekEnd);
        Long laterCount = taskAnalyticsRepository.countTasksWithinDateWithStatus(WORKSPACE_ID, TEAM_ID, OPEN_STATE_GROUPS, laterStart, laterEnd);

        assertThat(firstWeekCount).isEqualTo(2L);
        assertThat(laterCount).isEqualTo(1L);
    }

    @Test
    void should_count_active_tasks_of_state_groups() {
        List<ProjectWorkflowStateGroup> backlogOnly = List.of(ProjectWorkflowStateGroup.BACKLOG);

        Long count = taskAnalyticsRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, backlogOnly);

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void should_count_active_tasks_by_workflow_status_group() {
        List<TaskCountByWorkflowStatusGroupVo> counts = taskAnalyticsRepository.countTasksByWorkflowStatusGroups(WORKSPACE_ID, TEAM_ID);

        assertThat(counts)
                .extracting(TaskCountByWorkflowStatusGroupVo::getWorkflowStateGroup, TaskCountByWorkflowStatusGroupVo::getTaskCount)
                .containsExactlyInAnyOrder(
                        tuple(ProjectWorkflowStateGroup.BACKLOG, 2L),
                        tuple(ProjectWorkflowStateGroup.STARTED, 1L),
                        tuple(ProjectWorkflowStateGroup.COMPLETED, 1L));
    }

    private ZonedDateTime atLocalTime(int year, int month, int day) {
        LocalDateTime localDateTime = LocalDateTime.of(year, month, day, 0, 0);
        ZoneId zoneId = ZoneId.systemDefault();
        return localDateTime.atZone(zoneId);
    }
}
