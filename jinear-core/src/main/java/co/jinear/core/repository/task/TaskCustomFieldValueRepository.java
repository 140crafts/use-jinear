package co.jinear.core.repository.task;

import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskCustomFieldValueRepository extends JpaRepository<TaskCustomFieldValue, String> {

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TaskCustomFieldValue fieldValue
                set fieldValue.passiveId = :passiveId
                    where
                        fieldValue.taskId = :taskId and
                        fieldValue.taskCustomFieldId = :taskCustomFieldId and
                        fieldValue.passiveId is null
            """)
    void passivizeActiveValuesOfTaskField(@Param("taskId") String taskId, @Param("taskCustomFieldId") String taskCustomFieldId, @Param("passiveId") String passiveId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TaskCustomFieldValue fieldValue
                set fieldValue.passiveId = :passiveId
                    where
                        fieldValue.taskCustomFieldId = :taskCustomFieldId and
                        fieldValue.passiveId is null
            """)
    void passivizeActiveValuesOfFieldOnAllTasks(@Param("taskCustomFieldId") String taskCustomFieldId, @Param("passiveId") String passiveId);
}
