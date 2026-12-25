package co.jinear.core.controller.team;

import co.jinear.core.manager.project.ProjectWorkflowStatusManager;
import co.jinear.core.model.request.team.InitializeTeamWorkflowStatusRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusIconAndIconColorChangeRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamWorkflowStatusListingResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/team/workflow-status")
public class TeamWorkflowStatusController {

    private final ProjectWorkflowStatusManager projectWorkflowStatusManager;

    @GetMapping("/{teamId}/list")
    @ResponseStatus(HttpStatus.OK)
    public TeamWorkflowStatusListingResponse retrieveAllFromProject(@PathVariable String teamId) {
        return projectWorkflowStatusManager.retrieveAllFromProject(teamId);
    }

    @PostMapping("/{teamId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse initializeProjectWorkflowStatus(@PathVariable String teamId,
                                                     @Valid @RequestBody InitializeTeamWorkflowStatusRequest initializeTeamWorkflowStatusRequest) {
        return projectWorkflowStatusManager.initializeProjectWorkflowStatus(teamId, initializeTeamWorkflowStatusRequest);
    }

    @DeleteMapping("/{teamId}/{teamWorkflowStatusId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeProjectWorkflowStatus(@PathVariable String teamId,
                                                 @PathVariable String teamWorkflowStatusId) {
        return projectWorkflowStatusManager.removeProjectWorkflowStatus(teamId, teamWorkflowStatusId);
    }

    @PutMapping("/{teamId}/{teamWorkflowStatusId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeProjectWorkflowStatusName(@PathVariable String teamId,
                                                     @PathVariable String teamWorkflowStatusId,
                                                     @RequestBody TeamWorkflowStatusNameChangeRequest teamWorkflowStatusNameChangeRequest) {
        return projectWorkflowStatusManager.changeProjectWorkflowStatusName(teamId, teamWorkflowStatusId, teamWorkflowStatusNameChangeRequest);
    }

    @PutMapping("/{teamId}/{teamWorkflowStatusId}/icon")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeProjectWorkflowStatusIconAndIconColor(@PathVariable String teamId,
                                                                 @PathVariable String teamWorkflowStatusId,
                                                                 @Valid @RequestBody TeamWorkflowStatusIconAndIconColorChangeRequest teamWorkflowStatusIconAndIconColorChangeRequest) {
        return projectWorkflowStatusManager.changeProjectWorkflowStatusIconAndIconColor(teamId, teamWorkflowStatusId, teamWorkflowStatusIconAndIconColorChangeRequest);
    }

    @PutMapping("/{teamId}/change-order/{teamWorkflowStatusId}/with/{replaceWithTeamWorkflowStatusId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeOrder(@PathVariable String teamId,
                                    @PathVariable String teamWorkflowStatusId,
                                    @PathVariable String replaceWithTeamWorkflowStatusId) {
        return projectWorkflowStatusManager.changeOrder(teamId, teamWorkflowStatusId, replaceWithTeamWorkflowStatusId);
    }

    @PutMapping("/{teamId}/reorder")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse reorder(@PathVariable String teamId,
                                @Valid @RequestBody TeamWorkflowStatusReorderRequest teamWorkflowStatusReorderRequest) {
        return projectWorkflowStatusManager.reorder(teamId, teamWorkflowStatusReorderRequest);
    }
}
