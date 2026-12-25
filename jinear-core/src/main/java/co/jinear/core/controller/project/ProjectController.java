package co.jinear.core.controller.project;

import co.jinear.core.manager.project.ProjectInitializeManager;
import co.jinear.core.manager.project.ProjectRetrieveManager;
import co.jinear.core.manager.project.ProjectUpdateManager;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.project.ProjectIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.request.project.ProjectNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.model.response.project.ProjectResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/project")
public class ProjectController {

    private final ProjectInitializeManager projectInitializeManager;
    private final ProjectRetrieveManager projectRetrieveManager;
    private final ProjectUpdateManager projectUpdateManager;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse initializeProject(@Valid @RequestBody ProjectInitializeRequest projectInitializeRequest) {
        return projectInitializeManager.initializeProject(projectInitializeRequest);
    }

    @GetMapping("/from-workspace/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public ProjectListingResponse retrieveWorkspaceProjects(@PathVariable String workspaceId) {
        return projectRetrieveManager.retrieveWorkspaceProjects(workspaceId);
    }

    @PutMapping("/{projectId}/task-visibility-type/{taskVisibilityType}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateProjectTaskVisibilityType(@PathVariable String projectId,
                                                        @PathVariable ProjectTaskVisibilityType taskVisibilityType) {
        return projectUpdateManager.updateProjectTaskVisibilityType(projectId, taskVisibilityType);
    }

    @PutMapping("/{projectId}/name")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateProjectName(@PathVariable String projectId,
                                          @Valid @RequestBody ProjectNameUpdateRequest projectNameUpdateRequest) {
        return projectUpdateManager.updateProjectName(projectId, projectNameUpdateRequest);
    }

    @PutMapping("/{projectId}/icon")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeProjectIconAndIconColor(@PathVariable String projectId,
                                                      @Valid @RequestBody ProjectIconAndIconColorChangeRequest projectIconAndIconColorChangeRequest) {
        return projectUpdateManager.changeProjectIconAndIconColor(projectId, projectIconAndIconColorChangeRequest);
    }

    @PutMapping("/{projectId}/project-state/{projectState}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateProjectState(@PathVariable String projectId,
                                           @PathVariable ProjectStateType projectState) {
        return projectUpdateManager.updateProjectState(projectId, projectState);
    }
}
