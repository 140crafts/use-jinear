package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_repository_revert.sql")
class TaskRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-task-workspace";
    private static final String TEAM_ID = "jpa-task-team-open";
    private static final String MILESTONE_ID = "jpa-task-milestone";
    private static final int TASK_COUNT_ON_PAGE = 50;

    @Autowired
    private TaskRepository taskRepository;

    @AfterEach
    void tearDown() {
        Statistics statistics = retrieveStatistics();
        statistics.setStatisticsEnabled(false);
    }

    @Test
    void should_find_task_by_team_tag_no_without_deleted_tasks() {
        Optional<Task> activeTask = taskRepository.findByWorkspaceIdAndTeamIdAndTeamTagNoAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, 1);
        Optional<Task> deletedTask = taskRepository.findByWorkspaceIdAndTeamIdAndTeamTagNoAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, 5);
        Optional<Task> taskOfOtherTeam = taskRepository.findByWorkspaceIdAndTeamIdAndTeamTagNoAndPassiveIdIsNull(WORKSPACE_ID, "jpa-task-team-closed", 4);

        assertThat(activeTask).map(Task::getTaskId).contains("jpa-task-open-1");
        assertThat(deletedTask).isEmpty();
        assertThat(taskOfOtherTeam).isEmpty();
    }

    @Test
    void should_retrieve_team_tasks_of_state_groups_oldest_first_page_by_page() {
        List<TeamWorkflowStateGroup> workflowStateGroups = List.of(TeamWorkflowStateGroup.BACKLOG, TeamWorkflowStateGroup.STARTED);
        PageRequest firstPageRequest = PageRequest.of(0, 2);

        Page<Task> firstPage = taskRepository.findAllByWorkspaceIdAndTeamIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNullOrderByCreatedDateAsc(
                WORKSPACE_ID, TEAM_ID, workflowStateGroups, firstPageRequest);

        assertThat(firstPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-1", "jpa-task-open-2");
        assertThat(firstPage.getTotalElements()).isEqualTo(3L);
    }

    @Test
    void should_tell_if_an_active_task_of_the_teams_is_in_the_project() {
        List<String> teamIds = List.of(TEAM_ID);
        List<String> otherTeamIds = List.of("jpa-task-team-closed");

        boolean existsInProject = taskRepository.existsByTeamIdIsInAndProjectIdAndPassiveIdIsNull(teamIds, "jpa-task-project");
        boolean existsOnlyAsDeleted = taskRepository.existsByTeamIdIsInAndProjectIdAndPassiveIdIsNull(teamIds, "jpa-task-project-deleted");
        boolean existsInOtherTeam = taskRepository.existsByTeamIdIsInAndProjectIdAndPassiveIdIsNull(otherTeamIds, "jpa-task-project");

        assertThat(existsInProject).isTrue();
        assertThat(existsOnlyAsDeleted).isFalse();
        assertThat(existsInOtherTeam).isFalse();
    }

    @Test
    void should_clear_milestone_and_project_of_active_tasks_of_the_milestone() {
        boolean existsBefore = taskRepository.existsByMilestoneIdAndPassiveIdIsNull(MILESTONE_ID);

        taskRepository.updateAllMilestoneIdsAndProjectIdsAsNullWithMilestoneId(MILESTONE_ID);

        Task firstTask = testEntityManager.find(Task.class, "jpa-task-open-1");
        Task secondTask = testEntityManager.find(Task.class, "jpa-task-open-2");
        Task deletedTask = testEntityManager.find(Task.class, "jpa-task-open-deleted");
        Task taskWithoutMilestone = testEntityManager.find(Task.class, "jpa-task-open-3");
        boolean existsAfter = taskRepository.existsByMilestoneIdAndPassiveIdIsNull(MILESTONE_ID);
        assertThat(existsBefore).isTrue();
        assertThat(existsAfter).isFalse();
        assertThat(firstTask.getMilestoneId()).isNull();
        assertThat(firstTask.getProjectId()).isNull();
        assertThat(firstTask.getLastUpdatedDate()).isNotNull();
        assertThat(secondTask.getMilestoneId()).isNull();
        assertThat(secondTask.getProjectId()).isNull();
        assertThat(deletedTask.getMilestoneId()).isEqualTo(MILESTONE_ID);
        assertThat(deletedTask.getProjectId()).isEqualTo("jpa-task-project-deleted");
        assertThat(deletedTask.getLastUpdatedDate()).isNull();
        assertThat(taskWithoutMilestone.getLastUpdatedDate()).isNull();
    }

    @Test
    void should_load_relations_of_a_page_of_tasks_with_one_query_for_each_direction() {
        List<Task> tasksOnPage = retrieveTasksOnPageWithAnEmptyPersistenceContext();
        Statistics statistics = enabledAndClearedStatistics();

        tasksOnPage.forEach(this::readRelatedTasksAsTheTaskMappingDoes);

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2L);
    }

    @Test
    void should_keep_relations_of_a_batch_loaded_task_in_creation_order_without_passive_ones() {
        List<Task> tasksOnPage = retrieveTasksOnPageWithAnEmptyPersistenceContext();
        Task firstTask = tasksOnPage.getFirst();

        firstTask.getRelations().size();

        Task secondTask = tasksOnPage.get(1);
        assertThat(secondTask.getTaskId()).isEqualTo("jpa-task-batch-task-on-page-1");
        assertThat(secondTask.getRelations())
                .extracting(TaskRelation::getTaskRelationId)
                .containsExactly("jpa-task-batch-earlier-parent-relation", "jpa-task-batch-parent-relation-1", "jpa-task-batch-later-parent-relation");
    }

    private List<Task> retrieveTasksOnPageWithAnEmptyPersistenceContext() {
        testEntityManager.flush();
        testEntityManager.clear();
        List<String> taskIdsOnPage = IntStream.range(0, TASK_COUNT_ON_PAGE)
                .mapToObj(this::taskIdOnPage)
                .toList();
        return testEntityManager.getEntityManager()
                .createQuery("select task from Task task where task.taskId in :taskIds order by task.taskId", Task.class)
                .setParameter("taskIds", taskIdsOnPage)
                .getResultList();
    }

    private String taskIdOnPage(int index) {
        return "jpa-task-batch-task-on-page-" + index;
    }

    private Statistics enabledAndClearedStatistics() {
        Statistics statistics = retrieveStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        return statistics;
    }

    private Statistics retrieveStatistics() {
        SessionFactory sessionFactory = testEntityManager.getEntityManager().getEntityManagerFactory().unwrap(SessionFactory.class);
        return sessionFactory.getStatistics();
    }

    private void readRelatedTasksAsTheTaskMappingDoes(Task task) {
        task.getRelations().stream().map(TaskRelation::getRelatedTask).forEach(Task::getTitle);
        task.getRelatedIn().stream().map(TaskRelation::getTask).forEach(Task::getTitle);
    }
}
