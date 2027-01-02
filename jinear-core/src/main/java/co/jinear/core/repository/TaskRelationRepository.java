package co.jinear.core.repository;

import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TaskRelationRepository extends JpaRepository<TaskRelation, String> {

    Optional<TaskRelation> findByTaskRelationId(String taskRelationId);

    Optional<TaskRelation> findByTaskRelationIdAndPassiveIdIsNull(String taskRelationId);

    Optional<TaskRelation> findByTaskIdAndRelatedTaskIdAndRelationTypeAndPassiveIdIsNull(String taskId, String relatedTaskId, TaskRelationType relationType);

    @Query(value = """
            WITH RECURSIVE ancestor_task (task_id, visited_task_ids) AS (
                SELECT
                    tr.related_task_id,
                    CAST(tr.related_task_id AS VARCHAR)
                FROM task_relation tr
                WHERE tr.task_id = :descendantTaskId
                  AND tr.relation_type = :relationType
                  AND tr.passive_id IS NULL

                UNION ALL

                SELECT
                    tr.related_task_id,
                    CAST(ancestor_task.visited_task_ids || ' ' || tr.related_task_id AS VARCHAR)
                FROM task_relation tr
                INNER JOIN ancestor_task ON tr.task_id = ancestor_task.task_id
                WHERE tr.relation_type = :relationType
                  AND tr.passive_id IS NULL
                  AND POSITION(tr.related_task_id IN ancestor_task.visited_task_ids) = 0
            )
            SELECT COUNT(*) > 0
            FROM ancestor_task
            WHERE ancestor_task.task_id = :ancestorTaskId
            """, nativeQuery = true)
    boolean isTaskAncestorOfDescendantTask(@Param("ancestorTaskId") String ancestorTaskId, @Param("descendantTaskId") String descendantTaskId, @Param("relationType") String relationType);
}
