package co.jinear.core.repository;

import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkspaceActivityRepository extends JpaRepository<WorkspaceActivity, String> {

    Optional<WorkspaceActivity> findFirstByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(String workspaceId, List<String> projectIdList);

    Optional<WorkspaceActivity> findFirstByTaskIdAndTypeAndPassiveIdIsNullOrderByCreatedDateAsc(String taskId, WorkspaceActivityType type);
}
