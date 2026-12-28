package co.jinear.core.repository.task;

import co.jinear.core.model.entity.task.TaskCustomField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskCustomFieldRepository extends JpaRepository<TaskCustomField, String> {

    Optional<TaskCustomField> findByTaskCustomFieldIdAndPassiveIdIsNull(String taskCustomFieldId);

    List<TaskCustomField> findAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderAsc(String workspaceId);

    List<TaskCustomField> findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderAsc(String workspaceId, String projectId);

    Optional<TaskCustomField> findFirstByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderDesc(String workspaceId);

    Optional<TaskCustomField> findFirstByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderDesc(String workspaceId, String projectId);

    long countAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNull(String workspaceId);

    long countAllByWorkspaceIdAndProjectIdAndPassiveIdIsNull(String workspaceId, String projectId);

    @Query("""
            select customField.taskCustomFieldId from TaskCustomField customField
                where
                    customField.workspaceId = :workspaceId and
                    customField.passiveId is null and
                    lower(customField.name) = lower(:name)
            """)
    List<String> findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(@Param("workspaceId") String workspaceId, @Param("name") String name);

    @Query("""
            select customField.taskCustomFieldId from TaskCustomField customField
                where
                    customField.workspaceId = :workspaceId and
                    (customField.projectId is null or customField.projectId = :projectId) and
                    customField.passiveId is null and
                    lower(customField.name) = lower(:name)
            """)
    List<String> findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields(@Param("workspaceId") String workspaceId, @Param("projectId") String projectId, @Param("name") String name);
}
