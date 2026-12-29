package co.jinear.core.repository.task;

import co.jinear.core.model.entity.task.TaskQuickFilter;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskQuickFilterRepository extends JpaRepository<TaskQuickFilter, String> {

    @EntityGraph(attributePaths = "activeValues")
    Optional<TaskQuickFilter> findByTaskQuickFilterIdAndPassiveIdIsNull(String taskQuickFilterId);

    @EntityGraph(attributePaths = "activeValues")
    List<TaskQuickFilter> findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc(String projectId);

    long countAllByProjectIdAndPassiveIdIsNull(String projectId);

    @Query("""
            select quickFilter.taskQuickFilterId from TaskQuickFilter quickFilter
                where
                    quickFilter.projectId = :projectId and
                    quickFilter.passiveId is null and
                    lower(quickFilter.name) = lower(:name)
            """)
    List<String> findAllActiveIdsOfProjectWithNameIgnoringCase(@Param("projectId") String projectId, @Param("name") String name);

    @Query("""
            select quickFilter.order from TaskQuickFilter quickFilter
                where
                    quickFilter.taskQuickFilterId = :taskQuickFilterId and
                    quickFilter.passiveId is null
            """)
    Optional<Integer> findOrder(@Param("taskQuickFilterId") String taskQuickFilterId);

    @Query("""
            select max(quickFilter.order) from TaskQuickFilter quickFilter
                where
                    quickFilter.projectId = :projectId and
                    quickFilter.passiveId is null
            """)
    Optional<Integer> findLastOrder(@Param("projectId") String projectId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TaskQuickFilter quickFilter
                set quickFilter.order = quickFilter.order + 1
                    where
                        quickFilter.projectId = :projectId and
                        (:newOrder <= quickFilter.order and quickFilter.order < :currentOrder) and
                        quickFilter.passiveId is null
                """)
    void updateOrderUpward(@Param("projectId") String projectId,
                           @Param("currentOrder") int currentOrder,
                           @Param("newOrder") int newOrder);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TaskQuickFilter quickFilter
                set quickFilter.order = quickFilter.order - 1
                    where
                        quickFilter.projectId = :projectId and
                        (quickFilter.order > :currentOrder and quickFilter.order <= :newOrder) and
                        quickFilter.passiveId is null
                """)
    void updateOrderDownward(@Param("projectId") String projectId,
                             @Param("currentOrder") int currentOrder,
                             @Param("newOrder") int newOrder);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TaskQuickFilter quickFilter
                set quickFilter.order = :newOrder
                    where quickFilter.taskQuickFilterId = :taskQuickFilterId
                """)
    void updateOrder(@Param("taskQuickFilterId") String taskQuickFilterId,
                     @Param("newOrder") int newOrder);
}
