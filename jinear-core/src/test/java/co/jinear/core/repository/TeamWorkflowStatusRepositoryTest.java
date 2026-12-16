package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.team.TeamWorkflowStatus;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/team_workflow_status_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/team_workflow_status_repository_revert.sql")
class TeamWorkflowStatusRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-tws-workspace";
    private static final String TEAM_ONE_ID = "jpa-tws-team-1";
    private static final String TEAM_TWO_ID = "jpa-tws-team-2";

    @Autowired
    private TeamWorkflowStatusRepository teamWorkflowStatusRepository;

    @Test
    void should_find_active_status_by_id() {
        Optional<TeamWorkflowStatus> active = teamWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull("jpa-tws-backlog-1");
        Optional<TeamWorkflowStatus> removed = teamWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull("jpa-tws-backlog-removed");

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_list_active_statuses_of_team_by_order() {
        List<TeamWorkflowStatus> statuses = teamWorkflowStatusRepository.findAllByTeamIdAndPassiveIdIsNullOrderByOrderAsc(TEAM_ONE_ID);

        assertThat(statuses).extracting(TeamWorkflowStatus::getTeamWorkflowStatusId)
                .containsExactly("jpa-tws-backlog-1", "jpa-tws-backlog-2", "jpa-tws-started-3");
    }

    @Test
    void should_list_active_statuses_of_group_by_order() {
        List<TeamWorkflowStatus> statuses = teamWorkflowStatusRepository.findAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, TEAM_ONE_ID, TeamWorkflowStateGroup.BACKLOG);

        assertThat(statuses).extracting(TeamWorkflowStatus::getTeamWorkflowStatusId)
                .containsExactly("jpa-tws-backlog-1", "jpa-tws-backlog-2");
    }

    @Test
    void should_find_last_active_status_of_group() {
        Optional<TeamWorkflowStatus> last = teamWorkflowStatusRepository.findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(TEAM_ONE_ID, TeamWorkflowStateGroup.BACKLOG);
        Optional<TeamWorkflowStatus> emptyGroup = teamWorkflowStatusRepository.findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(TEAM_TWO_ID, TeamWorkflowStateGroup.STARTED);

        assertThat(last).map(TeamWorkflowStatus::getTeamWorkflowStatusId).contains("jpa-tws-backlog-2");
        assertThat(emptyGroup).isEmpty();
    }

    @Test
    void should_count_active_statuses_of_group() {
        Long backlogCount = teamWorkflowStatusRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ONE_ID, TeamWorkflowStateGroup.BACKLOG);
        Long completedCount = teamWorkflowStatusRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ONE_ID, TeamWorkflowStateGroup.COMPLETED);

        assertThat(backlogCount).isEqualTo(2L);
        assertThat(completedCount).isZero();
    }
}
