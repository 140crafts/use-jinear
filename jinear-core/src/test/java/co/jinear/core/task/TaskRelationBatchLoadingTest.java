package co.jinear.core.task;

import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskRelation;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.TestPropertySource;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackages = "co.jinear.core.model.entity")
@EnableJpaRepositories(basePackages = "co.jinear.core.repository.oauth")
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.liquibase.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:task-relation-batch-loading;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class TaskRelationBatchLoadingTest {

    private static final int TASK_COUNT_ON_PAGE = 50;
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void eachTaskOnThePageHasAParentAndASubtaskThatAreNotOnThePage() {
        entityManager.getEntityManager().createNativeQuery("set referential_integrity false").executeUpdate();
        IntStream.range(0, TASK_COUNT_ON_PAGE).forEach(this::taskOnPageWithAParentAndASubtask);
    }

    private void taskOnPageWithAParentAndASubtask(int index) {
        task("task-on-page-" + index);
        task("parent-" + index);
        task("subtask-" + index);
        relation("parent-relation-" + index, "task-on-page-" + index, "parent-" + index, CREATED_AT, null);
        relation("subtask-relation-" + index, "subtask-" + index, "task-on-page-" + index, CREATED_AT, null);
    }

    private void task(String taskId) {
        entityManager.getEntityManager()
                .createNativeQuery("insert into task (task_id, title, idate) values (?, ?, current_timestamp)")
                .setParameter(1, taskId)
                .setParameter(2, "Title of " + taskId)
                .executeUpdate();
    }

    private void relation(String taskRelationId, String taskId, String relatedTaskId, Instant createdAt, String passiveId) {
        entityManager.getEntityManager()
                .createNativeQuery("insert into task_relation (task_relation_id, task_id, related_task_id, relation_type, idate, passive_id) values (?, ?, ?, 'SUBTASK', ?, ?)")
                .setParameter(1, taskRelationId)
                .setParameter(2, taskId)
                .setParameter(3, relatedTaskId)
                .setParameter(4, Timestamp.from(createdAt))
                .setParameter(5, passiveId)
                .executeUpdate();
    }

    private List<Task> retrieveTasksOnPageWithAnEmptyPersistenceContext() {
        entityManager.flush();
        entityManager.clear();
        List<String> taskIdsOnPage = IntStream.range(0, TASK_COUNT_ON_PAGE)
                .mapToObj(index -> "task-on-page-" + index)
                .toList();
        return entityManager.getEntityManager()
                .createQuery("select task from Task task where task.taskId in :taskIds order by task.taskId", Task.class)
                .setParameter("taskIds", taskIdsOnPage)
                .getResultList();
    }

    private Statistics clearedStatistics() {
        Statistics statistics = entityManager.getEntityManager().getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        return statistics;
    }

    private void readRelatedTasksAsTheTaskMappingDoes(Task task) {
        task.getRelations().stream().map(TaskRelation::getRelatedTask).forEach(Task::getTitle);
        task.getRelatedIn().stream().map(TaskRelation::getTask).forEach(Task::getTitle);
    }

    @Test
    void theRelationsOfAPageOfTasksLoadWithOneQueryForEachDirection() {
        List<Task> tasksOnPage = retrieveTasksOnPageWithAnEmptyPersistenceContext();
        Statistics statistics = clearedStatistics();

        tasksOnPage.forEach(this::readRelatedTasksAsTheTaskMappingDoes);

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void aTaskLoadedInABatchKeepsItsRelationsInCreationOrderWithoutThePassiveOnes() {
        relation("later-parent-relation", "task-on-page-1", "parent-0", CREATED_AT.plus(1, ChronoUnit.HOURS), null);
        relation("earlier-parent-relation", "task-on-page-1", "parent-2", CREATED_AT.minus(1, ChronoUnit.HOURS), null);
        relation("removed-parent-relation", "task-on-page-1", "parent-3", CREATED_AT, "passive-1");
        List<Task> tasksOnPage = retrieveTasksOnPageWithAnEmptyPersistenceContext();

        tasksOnPage.getFirst().getRelations().size();

        assertThat(tasksOnPage.get(1).getRelations())
                .extracting(TaskRelation::getTaskRelationId)
                .containsExactly("earlier-parent-relation", "parent-relation-1", "later-parent-relation");
    }
}
