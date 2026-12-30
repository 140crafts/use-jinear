package co.jinear.core.repository.vcs;

import co.jinear.core.model.entity.vcs.VcsConnection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VcsConnectionRepository extends JpaRepository<VcsConnection, String> {

    Optional<VcsConnection> findByVcsConnectionIdAndWorkspaceIdAndPassiveIdIsNull(String vcsConnectionId, String workspaceId);

    List<VcsConnection> findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(String workspaceId);
}
