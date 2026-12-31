package co.jinear.core.service.agent;

import co.jinear.core.converter.agent.AgentDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.agent.AgentDto;
import co.jinear.core.model.entity.agent.Agent;
import co.jinear.core.repository.agent.AgentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentRetrieveService {

    private final AgentRepository agentRepository;
    private final AgentDtoConverter agentDtoConverter;

    public AgentDto retrieve(String agentId) {
        return agentDtoConverter.map(retrieveEntity(agentId));
    }

    public List<AgentDto> retrieveAllInWorkspace(String workspaceId) {
        return agentRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(workspaceId)
                .stream()
                .map(agentDtoConverter::map)
                .toList();
    }

    public Optional<String> retrieveOauthConnectionIdWithHashedTokenOptional(String hashedToken) {
        return agentRepository.findByHashedTokenAndPassiveIdIsNull(hashedToken)
                .map(Agent::getOauthConnectionId);
    }

    public Agent retrieveEntity(String agentId) {
        return agentRepository.findByAgentIdAndPassiveIdIsNull(agentId)
                .orElseThrow(NotFoundException::new);
    }

    public Agent retrieveEntityWithAccountId(String accountId) {
        return agentRepository.findByAccountIdAndPassiveIdIsNull(accountId)
                .orElseThrow(NotFoundException::new);
    }
}
