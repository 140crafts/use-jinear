package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/project_workflow_status_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/project_workflow_status_repository_revert.sql")
class ProjectWorkflowStatusRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-tws-workspace";
    private static final String PROJECT_ONE_ID = "jpa-tws-project-1";
    private static final String PROJECT_TWO_ID = "jpa-tws-project-2";

    @Autowired
    private ProjectWorkflowStatusRepository projectWorkflowStatusRepository;

    @Test
    void should_find_active_status_by_id() {
        Optional<ProjectWorkflowStatus> active = projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull("jpa-tws-backlog-1");
        Optional<ProjectWorkflowStatus> removed = projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull("jpa-tws-backlog-removed");

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_list_active_statuses_of_project_by_order() {
        List<ProjectWorkflowStatus> statuses = projectWorkflowStatusRepository.findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc(PROJECT_ONE_ID);

        assertThat(statuses).extracting(ProjectWorkflowStatus::getProjectWorkflowStatusId)
                .containsExactly("jpa-tws-backlog-1", "jpa-tws-backlog-2", "jpa-tws-started-3");
    }

    @Test
    void should_list_active_statuses_of_group_by_order() {
        List<ProjectWorkflowStatus> statuses = projectWorkflowStatusRepository.findAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, PROJECT_ONE_ID, ProjectWorkflowStateGroup.BACKLOG);

        assertThat(statuses).extracting(ProjectWorkflowStatus::getProjectWorkflowStatusId)
                .containsExactly("jpa-tws-backlog-1", "jpa-tws-backlog-2");
    }

    @Test
    void should_find_last_active_status_of_group() {
        Optional<ProjectWorkflowStatus> last = projectWorkflowStatusRepository.findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(PROJECT_ONE_ID, ProjectWorkflowStateGroup.BACKLOG);
        Optional<ProjectWorkflowStatus> emptyGroup = projectWorkflowStatusRepository.findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(PROJECT_TWO_ID, ProjectWorkflowStateGroup.STARTED);

        assertThat(last).map(ProjectWorkflowStatus::getProjectWorkflowStatusId).contains("jpa-tws-backlog-2");
        assertThat(emptyGroup).isEmpty();
    }

    @Test
    void should_count_active_statuses_of_group() {
        Long backlogCount = projectWorkflowStatusRepository.countAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ONE_ID, ProjectWorkflowStateGroup.BACKLOG);
        Long completedCount = projectWorkflowStatusRepository.countAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ONE_ID, ProjectWorkflowStateGroup.COMPLETED);

        assertThat(backlogCount).isEqualTo(2L);
        assertThat(completedCount).isZero();
    }
}
