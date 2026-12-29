package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_activity_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/workspace_activity_repository_revert.sql")
class WorkspaceActivityRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-wa-workspace-1";

    @Autowired
    private WorkspaceActivityRepository workspaceActivityRepository;

    @Test
    void should_find_latest_active_activity_of_given_projects() {
        Optional<WorkspaceActivity> latest = workspaceActivityRepository.findFirstByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, List.of("jpa-wa-project-1", "jpa-wa-project-2"));

        assertThat(latest).map(WorkspaceActivity::getWorkspaceActivityId).contains("jpa-wa-project-2-latest");
    }

    @Test
    void should_skip_removed_activity_and_activity_of_other_workspace() {
        Optional<WorkspaceActivity> latest = workspaceActivityRepository.findFirstByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, List.of("jpa-wa-project-1"));

        assertThat(latest).map(WorkspaceActivity::getWorkspaceActivityId).contains("jpa-wa-project-1-old");
    }

    @Test
    void should_find_nothing_when_project_list_is_empty() {
        Optional<WorkspaceActivity> latest = workspaceActivityRepository.findFirstByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, List.of());

        assertThat(latest).isEmpty();
    }

    @Test
    void should_find_active_activity_of_given_type_and_task() {
        Optional<WorkspaceActivity> taskCreatedActivity = workspaceActivityRepository.findFirstByTaskIdAndTypeAndPassiveIdIsNullOrderByCreatedDateAsc("jpa-wa-task-1", WorkspaceActivityType.TASK_INITIALIZED);

        assertThat(taskCreatedActivity).map(WorkspaceActivity::getWorkspaceActivityId).contains("jpa-wa-task-1-created");
    }
}
