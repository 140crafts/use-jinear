package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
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
    private static final String PROJECT_ID = "jpa-task-project-open";
    private static final int TASK_COUNT_ON_PAGE = 50;

    @Autowired
    private TaskRepository taskRepository;

    @AfterEach
    void tearDown() {
        Statistics statistics = retrieveStatistics();
        statistics.setStatisticsEnabled(false);
    }

    @Test
    void should_find_task_by_project_tag_no_without_deleted_tasks() {
        Optional<Task> activeTask = taskRepository.findByWorkspaceIdAndProjectIdAndProjectTagNoAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID, 1);
        Optional<Task> deletedTask = taskRepository.findByWorkspaceIdAndProjectIdAndProjectTagNoAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID, 5);
        Optional<Task> taskOfOtherProject = taskRepository.findByWorkspaceIdAndProjectIdAndProjectTagNoAndPassiveIdIsNull(WORKSPACE_ID, "jpa-task-project-closed", 4);

        assertThat(activeTask).map(Task::getTaskId).contains("jpa-task-open-1");
        assertThat(deletedTask).isEmpty();
        assertThat(taskOfOtherProject).isEmpty();
    }

    @Test
    void should_retrieve_project_tasks_of_state_groups_oldest_first_page_by_page() {
        List<ProjectWorkflowStateGroup> workflowStateGroups = List.of(ProjectWorkflowStateGroup.BACKLOG, ProjectWorkflowStateGroup.STARTED);
        PageRequest firstPageRequest = PageRequest.of(0, 2);

        Page<Task> firstPage = taskRepository.findAllByWorkspaceIdAndProjectIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNullOrderByCreatedDateAsc(
                WORKSPACE_ID, PROJECT_ID, workflowStateGroups, firstPageRequest);

        assertThat(firstPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-1", "jpa-task-open-2");
        assertThat(firstPage.getTotalElements()).isEqualTo(3L);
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
