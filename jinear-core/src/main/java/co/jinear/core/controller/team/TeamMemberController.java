package co.jinear.core.controller.team;

import co.jinear.core.manager.project.ProjectMemberManager;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamMembershipsResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/team/member")
public class TeamMemberController {

    private final ProjectMemberManager projectMemberManager;

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse addProjectMember(@Valid @RequestBody AddTeamMemberRequest addTeamMemberRequest) {
        return projectMemberManager.addProjectMember(addTeamMemberRequest);
    }

    @DeleteMapping("/{teamMemberId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse kickProjectMember(@PathVariable String teamMemberId) {
        return projectMemberManager.kickProjectMember(teamMemberId);
    }

    @PostMapping("/join/{teamId}")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse joinProject(@PathVariable String teamId) {
        return projectMemberManager.joinProject(teamId);
    }

    @DeleteMapping("/leave/{teamId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse leaveProject(@PathVariable String teamId) {
        return projectMemberManager.leaveProject(teamId);
    }

    @GetMapping("/list/{teamId}")
    @ResponseStatus(HttpStatus.OK)
    public TeamMemberListingResponse retrieveProjectMembers(@PathVariable String teamId,
                                                         @RequestParam(required = false, defaultValue = "0") Integer page) {
        return projectMemberManager.retrieveProjectMembers(teamId, page);
    }

    @GetMapping("/memberships/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public TeamMembershipsResponse retrieveMemberships(@PathVariable String workspaceId) {
        return projectMemberManager.retrieveMemberships(workspaceId);
    }
}
