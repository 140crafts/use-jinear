package co.jinear.core.controller.vcs;

import co.jinear.core.manager.vcs.VcsConnectionManager;
import co.jinear.core.model.request.vcs.VcsConnectionInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.vcs.VcsConnectionListingResponse;
import co.jinear.core.model.response.vcs.VcsConnectionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/vcs/connection/workspace/{workspaceId}")
public class VcsConnectionController {

    private final VcsConnectionManager vcsConnectionManager;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public VcsConnectionListingResponse retrieveConnectionsOfWorkspace(@PathVariable String workspaceId) {
        return vcsConnectionManager.retrieveConnectionsOfWorkspace(workspaceId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VcsConnectionResponse validateTokenAndInitializeConnection(@PathVariable String workspaceId,
                                                                      @Valid @RequestBody VcsConnectionInitializeRequest vcsConnectionInitializeRequest) {
        return vcsConnectionManager.validateTokenAndInitializeConnection(workspaceId, vcsConnectionInitializeRequest);
    }

    @DeleteMapping("/{vcsConnectionId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeConnection(@PathVariable String workspaceId, @PathVariable String vcsConnectionId) {
        return vcsConnectionManager.removeConnection(workspaceId, vcsConnectionId);
    }
}
