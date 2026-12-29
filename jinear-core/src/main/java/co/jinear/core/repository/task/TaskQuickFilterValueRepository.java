package co.jinear.core.repository.task;

import co.jinear.core.model.entity.task.TaskQuickFilterValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskQuickFilterValueRepository extends JpaRepository<TaskQuickFilterValue, String> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TaskQuickFilterValue quickFilterValue
                set quickFilterValue.passiveId = :passiveId
                    where
                        quickFilterValue.taskQuickFilterId = :taskQuickFilterId and
                        quickFilterValue.passiveId is null
            """)
    void passivizeActiveValuesOfQuickFilter(@Param("taskQuickFilterId") String taskQuickFilterId, @Param("passiveId") String passiveId);
}
