package co.jinear.core.service.agent;

import co.jinear.core.model.entity.agent.Agent;
import co.jinear.core.repository.agent.AgentRepository;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.service.passive.PassiveService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentRevokeService {

    private final AgentRepository agentRepository;
    private final AgentRetrieveService agentRetrieveService;
    private final OauthConnectionService oauthConnectionService;
    private final PassiveService passiveService;

    @Transactional
    public String revoke(String agentId, String revokedByAccountId) {
        Agent agent = agentRetrieveService.retrieveEntity(agentId);
        String passiveId = passiveService.createUserActionPassive(revokedByAccountId);
        agent.setPassiveId(passiveId);
        agentRepository.save(agent);
        oauthConnectionService.revoke(agent.getOauthConnectionId());
        log.info("Agent is revoked. agentId: {}, revokedByAccountId: {}", agentId, revokedByAccountId);
        return passiveId;
    }
}
