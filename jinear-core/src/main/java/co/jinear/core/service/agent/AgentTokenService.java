package co.jinear.core.service.agent;

import co.jinear.core.converter.agent.AgentLoginDtoConverter;
import co.jinear.core.model.dto.agent.AgentCredentialDto;
import co.jinear.core.model.dto.agent.AgentLoginDto;
import co.jinear.core.model.entity.agent.Agent;
import co.jinear.core.repository.agent.AgentRepository;
import co.jinear.core.system.agent.AgentSetupCodeHelper;
import co.jinear.core.system.agent.AgentTokenHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentTokenService {

    private final AgentRepository agentRepository;
    private final AgentRetrieveService agentRetrieveService;
    private final AgentTokenHelper agentTokenHelper;
    private final AgentSetupCodeHelper agentSetupCodeHelper;
    private final AgentLoginDtoConverter agentLoginDtoConverter;

    public AgentCredentialDto regenerateTokenWithSetupCode(String agentId) {
        Agent agent = agentRetrieveService.retrieveEntity(agentId);
        String token = replaceToken(agent);
        log.info("Agent token is regenerated. agentId: {}", agentId);
        return buildCredentialWithSetupCode(agent.getAgentId(), agent.getAccountId(), token);
    }

    public AgentLoginDto replaceTokenForLogin(String agentAccountId) {
        Agent agent = agentRetrieveService.retrieveEntityWithAccountId(agentAccountId);
        String token = replaceToken(agent);
        log.info("Agent has logged in and its previous token is replaced. agentId: {}", agent.getAgentId());
        return agentLoginDtoConverter.map(agent, token);
    }

    public AgentCredentialDto buildCredentialWithSetupCode(String agentId, String agentAccountId, String token) {
        AgentCredentialDto agentCredentialDto = new AgentCredentialDto();
        agentCredentialDto.setAgentId(agentId);
        agentCredentialDto.setAccountId(agentAccountId);
        agentCredentialDto.setToken(token);
        agentCredentialDto.setSetupCode(agentSetupCodeHelper.buildSetupCode(token));
        return agentCredentialDto;
    }

    private String replaceToken(Agent agent) {
        String token = agentTokenHelper.generateToken();
        agent.setHashedToken(agentTokenHelper.hash(token));
        agentRepository.save(agent);
        return token;
    }
}
