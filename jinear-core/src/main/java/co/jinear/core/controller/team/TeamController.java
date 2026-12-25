package co.jinear.core.controller.team;

import co.jinear.core.manager.project.ProjectInitializeManager;
import co.jinear.core.manager.project.ProjectRetrieveManager;
import co.jinear.core.manager.project.ProjectUpdateManager;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.request.team.TeamNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.model.response.team.TeamResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/team")
public class TeamController {

    private final ProjectInitializeManager projectInitializeManager;
    private final ProjectRetrieveManager projectRetrieveManager;
    private final ProjectUpdateManager projectUpdateManager;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamResponse initializeProject(@Valid @RequestBody TeamInitializeRequest teamInitializeRequest) {
        return projectInitializeManager.initializeProject(teamInitializeRequest);
    }

    @GetMapping("/from-workspace/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public TeamListingResponse retrieveWorkspaceProjects(@PathVariable String workspaceId) {
        return projectRetrieveManager.retrieveWorkspaceProjects(workspaceId);
    }

    @PutMapping("/{teamId}/task-visibility-type/{taskVisibilityType}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateProjectTaskVisibilityType(@PathVariable String teamId,
                                                     @PathVariable ProjectTaskVisibilityType taskVisibilityType) {
        return projectUpdateManager.updateProjectTaskVisibilityType(teamId, taskVisibilityType);
    }

    @PutMapping("/{teamId}/name")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateProjectName(@PathVariable String teamId,
                                       @Valid @RequestBody TeamNameUpdateRequest teamNameUpdateRequest) {
        return projectUpdateManager.updateProjectName(teamId, teamNameUpdateRequest);
    }

    @PutMapping("/{teamId}/team-state/{teamState}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateProjectState(@PathVariable String teamId,
                                        @PathVariable ProjectStateType teamState) {
        return projectUpdateManager.updateProjectState(teamId, teamState);
    }
}
