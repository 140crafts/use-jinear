package co.jinear.core.repository.task;

import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TaskCustomFieldOptionRepository extends JpaRepository<TaskCustomFieldOption, String> {

    Optional<TaskCustomFieldOption> findByTaskCustomFieldOptionIdAndPassiveIdIsNull(String taskCustomFieldOptionId);

    List<TaskCustomFieldOption> findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(String taskCustomFieldId);

    List<TaskCustomFieldOption> findAllByTaskCustomFieldIdInAndPassiveIdIsNullOrderByOrderAsc(Collection<String> taskCustomFieldIds);

    Optional<TaskCustomFieldOption> findFirstByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderDesc(String taskCustomFieldId);

    long countAllByTaskCustomFieldIdAndPassiveIdIsNull(String taskCustomFieldId);

    @Query("""
            select fieldOption.taskCustomFieldOptionId from TaskCustomFieldOption fieldOption
                where
                    fieldOption.taskCustomFieldId = :taskCustomFieldId and
                    fieldOption.passiveId is null and
                    lower(fieldOption.label) = lower(:label)
            """)
    List<String> findAllActiveIdsWithLabelIgnoringCase(@Param("taskCustomFieldId") String taskCustomFieldId, @Param("label") String label);
}
