package co.jinear.core.repository;

import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectWorkflowStatusRepository extends JpaRepository<ProjectWorkflowStatus, String> {

    Optional<ProjectWorkflowStatus> findByTeamWorkflowStatusIdAndPassiveIdIsNull(String teamWorkflowStatusId);

    List<ProjectWorkflowStatus> findAllByTeamIdAndPassiveIdIsNullOrderByOrderAsc( String teamId);

    List<ProjectWorkflowStatus> findAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup);

    Optional<ProjectWorkflowStatus> findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(String teamId, ProjectWorkflowStateGroup workflowStateGroup);

    Long countAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNull(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup);
}
