package co.jinear.core.repository.agent;

import co.jinear.core.model.entity.agent.Agent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgentRepository extends JpaRepository<Agent, String> {

    Optional<Agent> findByAgentIdAndPassiveIdIsNull(String agentId);

    Optional<Agent> findByAccountIdAndPassiveIdIsNull(String accountId);

    Optional<Agent> findByHashedTokenAndPassiveIdIsNull(String hashedToken);

    List<Agent> findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(String workspaceId);
}
