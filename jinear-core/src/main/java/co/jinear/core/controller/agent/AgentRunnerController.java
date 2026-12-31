package co.jinear.core.controller.agent;

import co.jinear.core.manager.agent.AgentRunnerManager;
import co.jinear.core.model.response.agent.AgentLoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/agent-runner")
public class AgentRunnerController {

    private final AgentRunnerManager agentRunnerManager;

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public AgentLoginResponse login() {
        return agentRunnerManager.login();
    }
}
