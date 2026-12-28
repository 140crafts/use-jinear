package co.jinear.core.repository;

import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectWorkflowStatusRepository extends JpaRepository<ProjectWorkflowStatus, String> {

    Optional<ProjectWorkflowStatus> findByProjectWorkflowStatusIdAndPassiveIdIsNull(String projectWorkflowStatusId);

    List<ProjectWorkflowStatus> findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc( String projectId);

    List<ProjectWorkflowStatus> findAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup);

    Optional<ProjectWorkflowStatus> findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(String projectId, ProjectWorkflowStateGroup workflowStateGroup);

    Long countAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNull(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup);
}
