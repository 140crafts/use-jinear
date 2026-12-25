package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/team_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/team_repository_revert.sql")
class ProjectRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-team-workspace-1";
    private static final String OTHER_WORKSPACE_ID = "jpa-team-workspace-2";
    private static final String ALPHA = "jpa-team-alpha";
    private static final String BETA = "jpa-team-beta";
    private static final String GAMMA = "jpa-team-gamma";

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void should_list_active_teams_of_workspace_oldest_first() {
        List<Project> projects = projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID);

        assertThat(projects).extracting(Project::getTeamId).containsExactly(BETA, ALPHA);
    }

    @Test
    void should_find_active_team_by_id() {
        Optional<Project> active = projectRepository.findByTeamIdAndPassiveIdIsNull(ALPHA);
        Optional<Project> removed = projectRepository.findByTeamIdAndPassiveIdIsNull(GAMMA);

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_team_by_name_inside_workspace_including_removed_teams() {
        Optional<Project> inWorkspace = projectRepository.findByNameAndWorkspaceId("Alpha", WORKSPACE_ID);
        Optional<Project> removed = projectRepository.findByNameAndWorkspaceId("Gamma", WORKSPACE_ID);
        Optional<Project> inOtherWorkspace = projectRepository.findByNameAndWorkspaceId("Beta", OTHER_WORKSPACE_ID);

        assertThat(inWorkspace).map(Project::getTeamId).contains(ALPHA);
        assertThat(removed).map(Project::getTeamId).contains(GAMMA);
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_find_active_team_by_tag_inside_workspace() {
        Optional<Project> inWorkspace = projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("al", WORKSPACE_ID);
        Optional<Project> inOtherWorkspace = projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("al", OTHER_WORKSPACE_ID);
        Optional<Project> removed = projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("ga", WORKSPACE_ID);

        assertThat(inWorkspace).map(Project::getTeamId).contains(ALPHA);
        assertThat(inOtherWorkspace).map(Project::getTeamId).contains("jpa-team-alpha-other");
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_active_team_by_username_inside_workspace() {
        Optional<Project> active = projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("beta", WORKSPACE_ID);
        Optional<Project> removed = projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("gamma", WORKSPACE_ID);
        Optional<Project> inOtherWorkspace = projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("beta", OTHER_WORKSPACE_ID);

        assertThat(active).map(Project::getTeamId).contains(BETA);
        assertThat(removed).isEmpty();
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_tell_whether_active_team_has_given_state() {
        boolean alphaActive = projectRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, ALPHA, ProjectStateType.ACTIVE);
        boolean betaActive = projectRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, BETA, ProjectStateType.ACTIVE);
        boolean betaArchived = projectRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, BETA, ProjectStateType.ARCHIVED);
        boolean removedActive = projectRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, GAMMA, ProjectStateType.ACTIVE);
        boolean wrongWorkspace = projectRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(OTHER_WORKSPACE_ID, ALPHA, ProjectStateType.ACTIVE);

        assertThat(alphaActive).isTrue();
        assertThat(betaActive).isFalse();
        assertThat(betaArchived).isTrue();
        assertThat(removedActive).isFalse();
        assertThat(wrongWorkspace).isFalse();
    }

    @Test
    void should_count_active_teams_in_given_state_among_given_ids() {
        Long activeCount = projectRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, List.of(ALPHA, BETA, GAMMA), ProjectStateType.ACTIVE);
        Long archivedCount = projectRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, List.of(ALPHA, BETA, GAMMA), ProjectStateType.ARCHIVED);

        assertThat(activeCount).isEqualTo(1L);
        assertThat(archivedCount).isEqualTo(1L);
    }

    @Test
    void should_count_teams_that_are_not_removed() {
        Long count = projectRepository.countAllByPassiveIdIsNull();

        long expected = projectRepository.findAll().stream().filter(team -> team.getPassiveId() == null).count();
        assertThat(count).isEqualTo(expected);
        assertThat(count).isGreaterThanOrEqualTo(3L);
    }
}
