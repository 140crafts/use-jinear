package co.jinear.core.manager.agent;

import co.jinear.core.model.dto.agent.AgentLoginDto;
import co.jinear.core.model.response.agent.AgentLoginResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.agent.AgentTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentRunnerManager {

    private final SessionInfoService sessionInfoService;
    private final AgentTokenService agentTokenService;

    public AgentLoginResponse login() {
        String currentAccountId = sessionInfoService.currentAccountId();
        log.info("Agent login has started. currentAccountId: {}", currentAccountId);
        AgentLoginDto agentLoginDto = agentTokenService.replaceTokenForLogin(currentAccountId);
        return mapResponse(agentLoginDto);
    }

    private AgentLoginResponse mapResponse(AgentLoginDto agentLoginDto) {
        AgentLoginResponse agentLoginResponse = new AgentLoginResponse();
        agentLoginResponse.setAgentLoginDto(agentLoginDto);
        return agentLoginResponse;
    }
}
