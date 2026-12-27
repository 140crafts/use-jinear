package co.jinear.core.controller.agent;

import co.jinear.core.manager.agent.AgentManager;
import co.jinear.core.model.request.agent.AgentInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.agent.AgentCredentialResponse;
import co.jinear.core.model.response.agent.AgentListingResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/agent")
public class AgentController {

    private final AgentManager agentManager;

    @PostMapping("/workspace/{workspaceId}")
    @ResponseStatus(HttpStatus.CREATED)
    public AgentCredentialResponse initializeAgent(@PathVariable String workspaceId,
                                                   @Valid @RequestBody AgentInitializeRequest agentInitializeRequest) {
        return agentManager.initializeAgent(workspaceId, agentInitializeRequest);
    }

    @GetMapping("/workspace/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public AgentListingResponse retrieveAgentsInWorkspace(@PathVariable String workspaceId) {
        return agentManager.retrieveAgentsInWorkspace(workspaceId);
    }

    @PostMapping("/{agentId}/token")
    @ResponseStatus(HttpStatus.OK)
    public AgentCredentialResponse regenerateToken(@PathVariable String agentId) {
        return agentManager.regenerateToken(agentId);
    }

    @DeleteMapping("/{agentId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse revokeAgent(@PathVariable String agentId) {
        return agentManager.revokeAgent(agentId);
    }

    @PostMapping(value = "/{agentId}/profile-picture", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeAgentProfilePicture(@PathVariable String agentId, @RequestParam("file") MultipartFile file) {
        return agentManager.changeAgentProfilePicture(agentId, file);
    }
}
