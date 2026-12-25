package co.jinear.core.repository;

import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, String> {

    List<Project> findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(String workspaceId);

    Optional<Project> findByTeamIdAndPassiveIdIsNull(String teamId);

    Optional<Project> findByNameAndWorkspaceId(String name, String workspaceId);

    Optional<Project> findByTagAndWorkspaceIdAndPassiveIdIsNull(String tag, String workspaceId);

    Optional<Project> findByUsernameAndWorkspaceIdAndPassiveIdIsNull(String username, String workspaceId);

    boolean existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(String workspaceId, String teamId, ProjectStateType projectStateType);

    Long countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(String workspaceId, List<String> teamId, ProjectStateType projectStateType);

    Long countAllByPassiveIdIsNull();
}
