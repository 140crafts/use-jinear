package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.enumtype.team.TeamStateType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/team_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/team_repository_revert.sql")
class TeamRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-team-workspace-1";
    private static final String OTHER_WORKSPACE_ID = "jpa-team-workspace-2";
    private static final String ALPHA = "jpa-team-alpha";
    private static final String BETA = "jpa-team-beta";
    private static final String GAMMA = "jpa-team-gamma";

    @Autowired
    private TeamRepository teamRepository;

    @Test
    void should_list_active_teams_of_workspace_oldest_first() {
        List<Team> teams = teamRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID);

        assertThat(teams).extracting(Team::getTeamId).containsExactly(BETA, ALPHA);
    }

    @Test
    void should_find_active_team_by_id() {
        Optional<Team> active = teamRepository.findByTeamIdAndPassiveIdIsNull(ALPHA);
        Optional<Team> removed = teamRepository.findByTeamIdAndPassiveIdIsNull(GAMMA);

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_team_by_name_inside_workspace_including_removed_teams() {
        Optional<Team> inWorkspace = teamRepository.findByNameAndWorkspaceId("Alpha", WORKSPACE_ID);
        Optional<Team> removed = teamRepository.findByNameAndWorkspaceId("Gamma", WORKSPACE_ID);
        Optional<Team> inOtherWorkspace = teamRepository.findByNameAndWorkspaceId("Beta", OTHER_WORKSPACE_ID);

        assertThat(inWorkspace).map(Team::getTeamId).contains(ALPHA);
        assertThat(removed).map(Team::getTeamId).contains(GAMMA);
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_find_active_team_by_tag_inside_workspace() {
        Optional<Team> inWorkspace = teamRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("al", WORKSPACE_ID);
        Optional<Team> inOtherWorkspace = teamRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("al", OTHER_WORKSPACE_ID);
        Optional<Team> removed = teamRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("ga", WORKSPACE_ID);

        assertThat(inWorkspace).map(Team::getTeamId).contains(ALPHA);
        assertThat(inOtherWorkspace).map(Team::getTeamId).contains("jpa-team-alpha-other");
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_active_team_by_username_inside_workspace() {
        Optional<Team> active = teamRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("beta", WORKSPACE_ID);
        Optional<Team> removed = teamRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("gamma", WORKSPACE_ID);
        Optional<Team> inOtherWorkspace = teamRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("beta", OTHER_WORKSPACE_ID);

        assertThat(active).map(Team::getTeamId).contains(BETA);
        assertThat(removed).isEmpty();
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_tell_whether_active_team_has_given_state() {
        boolean alphaActive = teamRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, ALPHA, TeamStateType.ACTIVE);
        boolean betaActive = teamRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, BETA, TeamStateType.ACTIVE);
        boolean betaArchived = teamRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, BETA, TeamStateType.ARCHIVED);
        boolean removedActive = teamRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, GAMMA, TeamStateType.ACTIVE);
        boolean wrongWorkspace = teamRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(OTHER_WORKSPACE_ID, ALPHA, TeamStateType.ACTIVE);

        assertThat(alphaActive).isTrue();
        assertThat(betaActive).isFalse();
        assertThat(betaArchived).isTrue();
        assertThat(removedActive).isFalse();
        assertThat(wrongWorkspace).isFalse();
    }

    @Test
    void should_count_active_teams_in_given_state_among_given_ids() {
        Long activeCount = teamRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, List.of(ALPHA, BETA, GAMMA), TeamStateType.ACTIVE);
        Long archivedCount = teamRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, List.of(ALPHA, BETA, GAMMA), TeamStateType.ARCHIVED);

        assertThat(activeCount).isEqualTo(1L);
        assertThat(archivedCount).isEqualTo(1L);
    }

    @Test
    void should_count_teams_that_are_not_removed() {
        Long count = teamRepository.countAllByPassiveIdIsNull();

        long expected = teamRepository.findAll().stream().filter(team -> team.getPassiveId() == null).count();
        assertThat(count).isEqualTo(expected);
        assertThat(count).isGreaterThanOrEqualTo(3L);
    }
}
