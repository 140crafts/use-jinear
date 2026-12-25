package co.jinear.core.controller.project;

import co.jinear.core.manager.project.ProjectMemberManager;
import co.jinear.core.model.request.project.AddProjectMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.response.project.ProjectMembershipsResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/project/member")
public class ProjectMemberController {

    private final ProjectMemberManager projectMemberManager;

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse addProjectMember(@Valid @RequestBody AddProjectMemberRequest addProjectMemberRequest) {
        return projectMemberManager.addProjectMember(addProjectMemberRequest);
    }

    @DeleteMapping("/{projectMemberId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse kickProjectMember(@PathVariable String projectMemberId) {
        return projectMemberManager.kickProjectMember(projectMemberId);
    }

    @PostMapping("/join/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse joinProject(@PathVariable String projectId) {
        return projectMemberManager.joinProject(projectId);
    }

    @DeleteMapping("/leave/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse leaveProject(@PathVariable String projectId) {
        return projectMemberManager.leaveProject(projectId);
    }

    @GetMapping("/list/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ProjectMemberListingResponse retrieveProjectMembers(@PathVariable String projectId,
                                                            @RequestParam(required = false, defaultValue = "0") Integer page) {
        return projectMemberManager.retrieveProjectMembers(projectId, page);
    }

    @GetMapping("/memberships/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public ProjectMembershipsResponse retrieveMemberships(@PathVariable String workspaceId) {
        return projectMemberManager.retrieveMemberships(workspaceId);
    }
}
