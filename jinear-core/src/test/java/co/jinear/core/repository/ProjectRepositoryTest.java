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

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/project_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/project_repository_revert.sql")
class ProjectRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-project-workspace-1";
    private static final String OTHER_WORKSPACE_ID = "jpa-project-workspace-2";
    private static final String ALPHA = "jpa-project-alpha";
    private static final String BETA = "jpa-project-beta";
    private static final String GAMMA = "jpa-project-gamma";

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void should_list_active_projects_of_workspace_oldest_first() {
        List<Project> projects = projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID);

        assertThat(projects).extracting(Project::getProjectId).containsExactly(BETA, ALPHA);
    }

    @Test
    void should_find_active_project_by_id() {
        Optional<Project> active = projectRepository.findByProjectIdAndPassiveIdIsNull(ALPHA);
        Optional<Project> removed = projectRepository.findByProjectIdAndPassiveIdIsNull(GAMMA);

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_project_by_name_inside_workspace_including_removed_projects() {
        Optional<Project> inWorkspace = projectRepository.findByNameAndWorkspaceId("Alpha", WORKSPACE_ID);
        Optional<Project> removed = projectRepository.findByNameAndWorkspaceId("Gamma", WORKSPACE_ID);
        Optional<Project> inOtherWorkspace = projectRepository.findByNameAndWorkspaceId("Beta", OTHER_WORKSPACE_ID);

        assertThat(inWorkspace).map(Project::getProjectId).contains(ALPHA);
        assertThat(removed).map(Project::getProjectId).contains(GAMMA);
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_find_active_project_by_tag_inside_workspace() {
        Optional<Project> inWorkspace = projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("al", WORKSPACE_ID);
        Optional<Project> inOtherWorkspace = projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("al", OTHER_WORKSPACE_ID);
        Optional<Project> removed = projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull("ga", WORKSPACE_ID);

        assertThat(inWorkspace).map(Project::getProjectId).contains(ALPHA);
        assertThat(inOtherWorkspace).map(Project::getProjectId).contains("jpa-project-alpha-other");
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_active_project_by_username_inside_workspace() {
        Optional<Project> active = projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("beta", WORKSPACE_ID);
        Optional<Project> removed = projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("gamma", WORKSPACE_ID);
        Optional<Project> inOtherWorkspace = projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull("beta", OTHER_WORKSPACE_ID);

        assertThat(active).map(Project::getProjectId).contains(BETA);
        assertThat(removed).isEmpty();
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_tell_whether_active_project_has_given_state() {
        boolean alphaActive = projectRepository.existsByWorkspaceIdAndProjectIdAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, ALPHA, ProjectStateType.ACTIVE);
        boolean betaActive = projectRepository.existsByWorkspaceIdAndProjectIdAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, BETA, ProjectStateType.ACTIVE);
        boolean betaArchived = projectRepository.existsByWorkspaceIdAndProjectIdAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, BETA, ProjectStateType.ARCHIVED);
        boolean removedActive = projectRepository.existsByWorkspaceIdAndProjectIdAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, GAMMA, ProjectStateType.ACTIVE);
        boolean wrongWorkspace = projectRepository.existsByWorkspaceIdAndProjectIdAndProjectStateAndPassiveIdIsNull(OTHER_WORKSPACE_ID, ALPHA, ProjectStateType.ACTIVE);

        assertThat(alphaActive).isTrue();
        assertThat(betaActive).isFalse();
        assertThat(betaArchived).isTrue();
        assertThat(removedActive).isFalse();
        assertThat(wrongWorkspace).isFalse();
    }

    @Test
    void should_count_active_projects_in_given_state_among_given_ids() {
        Long activeCount = projectRepository.countAllByWorkspaceIdAndProjectIdIsInAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, List.of(ALPHA, BETA, GAMMA), ProjectStateType.ACTIVE);
        Long archivedCount = projectRepository.countAllByWorkspaceIdAndProjectIdIsInAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, List.of(ALPHA, BETA, GAMMA), ProjectStateType.ARCHIVED);

        assertThat(activeCount).isEqualTo(1L);
        assertThat(archivedCount).isEqualTo(1L);
    }

    @Test
    void should_count_projects_that_are_not_removed() {
        Long count = projectRepository.countAllByPassiveIdIsNull();

        long expected = projectRepository.findAll().stream().filter(project -> project.getPassiveId() == null).count();
        assertThat(count).isEqualTo(expected);
        assertThat(count).isGreaterThanOrEqualTo(3L);
    }
}
