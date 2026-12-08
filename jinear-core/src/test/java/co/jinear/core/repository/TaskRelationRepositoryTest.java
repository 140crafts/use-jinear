package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_repository_revert.sql")
class TaskRelationRepositoryTest extends BaseJpaTest {

    private static final String TASK_ID = "jpa-task-batch-task-on-page-1";
    private static final String REMOVED_RELATION_ID = "jpa-task-batch-removed-parent-relation";

    @Autowired
    private TaskRelationRepository taskRelationRepository;

    @Test
    void should_find_removed_relation_only_without_passive_filter() {
        Optional<TaskRelation> withoutPassiveFilter = taskRelationRepository.findByTaskRelationId(REMOVED_RELATION_ID);
        Optional<TaskRelation> withPassiveFilter = taskRelationRepository.findByTaskRelationIdAndPassiveIdIsNull(REMOVED_RELATION_ID);

        assertThat(withoutPassiveFilter).map(TaskRelation::getPassiveId).contains("jpa-passive");
        assertThat(withPassiveFilter).isEmpty();
    }

    @Test
    void should_find_active_relation_between_tasks() {
        Optional<TaskRelation> activeRelation = taskRelationRepository.findByTaskIdAndRelatedTaskIdAndRelationTypeAndPassiveIdIsNull(
                TASK_ID, "jpa-task-batch-parent-1", TaskRelationType.SUBTASK);
        Optional<TaskRelation> removedRelation = taskRelationRepository.findByTaskIdAndRelatedTaskIdAndRelationTypeAndPassiveIdIsNull(
                TASK_ID, "jpa-task-batch-parent-3", TaskRelationType.SUBTASK);
        Optional<TaskRelation> reversedRelation = taskRelationRepository.findByTaskIdAndRelatedTaskIdAndRelationTypeAndPassiveIdIsNull(
                "jpa-task-batch-parent-1", TASK_ID, TaskRelationType.SUBTASK);

        assertThat(activeRelation).map(TaskRelation::getTaskRelationId).contains("jpa-task-batch-parent-relation-1");
        assertThat(removedRelation).isEmpty();
        assertThat(reversedRelation).isEmpty();
    }
}
