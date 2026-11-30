package co.jinear.core.repository.task;

import co.jinear.core.model.entity.task.TaskCustomField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskCustomFieldRepository extends JpaRepository<TaskCustomField, String> {

    Optional<TaskCustomField> findByTaskCustomFieldIdAndPassiveIdIsNull(String taskCustomFieldId);

    List<TaskCustomField> findAllByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNullOrderByOrderAsc(String workspaceId);

    List<TaskCustomField> findAllByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByOrderAsc(String workspaceId, String teamId);

    Optional<TaskCustomField> findFirstByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNullOrderByOrderDesc(String workspaceId);

    Optional<TaskCustomField> findFirstByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByOrderDesc(String workspaceId, String teamId);

    long countAllByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNull(String workspaceId);

    long countAllByWorkspaceIdAndTeamIdAndPassiveIdIsNull(String workspaceId, String teamId);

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
                    (customField.teamId is null or customField.teamId = :teamId) and
                    customField.passiveId is null and
                    lower(customField.name) = lower(:name)
            """)
    List<String> findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrTeamOwnFields(@Param("workspaceId") String workspaceId, @Param("teamId") String teamId, @Param("name") String name);
}
