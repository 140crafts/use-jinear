package co.jinear.core.controller.project;

import co.jinear.core.manager.project.ProjectWorkflowStatusManager;
import co.jinear.core.model.request.project.InitializeProjectWorkflowStatusRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/project/workflow-status")
public class ProjectWorkflowStatusController {

    private final ProjectWorkflowStatusManager projectWorkflowStatusManager;

    @GetMapping("/{projectId}/list")
    @ResponseStatus(HttpStatus.OK)
    public ProjectWorkflowStatusListingResponse retrieveAllFromProject(@PathVariable String projectId) {
        return projectWorkflowStatusManager.retrieveAllFromProject(projectId);
    }

    @PostMapping("/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse initializeProjectWorkflowStatus(@PathVariable String projectId,
                                                        @Valid @RequestBody InitializeProjectWorkflowStatusRequest initializeProjectWorkflowStatusRequest) {
        return projectWorkflowStatusManager.initializeProjectWorkflowStatus(projectId, initializeProjectWorkflowStatusRequest);
    }

    @DeleteMapping("/{projectId}/{projectWorkflowStatusId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeProjectWorkflowStatus(@PathVariable String projectId,
                                                    @PathVariable String projectWorkflowStatusId) {
        return projectWorkflowStatusManager.removeProjectWorkflowStatus(projectId, projectWorkflowStatusId);
    }

    @PutMapping("/{projectId}/{projectWorkflowStatusId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeProjectWorkflowStatusName(@PathVariable String projectId,
                                                        @PathVariable String projectWorkflowStatusId,
                                                        @RequestBody ProjectWorkflowStatusNameChangeRequest projectWorkflowStatusNameChangeRequest) {
        return projectWorkflowStatusManager.changeProjectWorkflowStatusName(projectId, projectWorkflowStatusId, projectWorkflowStatusNameChangeRequest);
    }

    @PutMapping("/{projectId}/{projectWorkflowStatusId}/icon")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeProjectWorkflowStatusIconAndIconColor(@PathVariable String projectId,
                                                                    @PathVariable String projectWorkflowStatusId,
                                                                    @Valid @RequestBody ProjectWorkflowStatusIconAndIconColorChangeRequest projectWorkflowStatusIconAndIconColorChangeRequest) {
        return projectWorkflowStatusManager.changeProjectWorkflowStatusIconAndIconColor(projectId, projectWorkflowStatusId, projectWorkflowStatusIconAndIconColorChangeRequest);
    }

    @PutMapping("/{projectId}/change-order/{projectWorkflowStatusId}/with/{replaceWithProjectWorkflowStatusId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeOrder(@PathVariable String projectId,
                                    @PathVariable String projectWorkflowStatusId,
                                    @PathVariable String replaceWithProjectWorkflowStatusId) {
        return projectWorkflowStatusManager.changeOrder(projectId, projectWorkflowStatusId, replaceWithProjectWorkflowStatusId);
    }

    @PutMapping("/{projectId}/reorder")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse reorder(@PathVariable String projectId,
                                @Valid @RequestBody ProjectWorkflowStatusReorderRequest projectWorkflowStatusReorderRequest) {
        return projectWorkflowStatusManager.reorder(projectId, projectWorkflowStatusReorderRequest);
    }
}
