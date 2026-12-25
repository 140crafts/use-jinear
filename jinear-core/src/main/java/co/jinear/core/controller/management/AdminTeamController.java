package co.jinear.core.controller.management;

import co.jinear.core.manager.management.AdminProjectManager;
import co.jinear.core.model.request.management.AdminTeamMemberAddRequest;
import co.jinear.core.model.request.management.AdminTeamRenameRequest;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/admin/team")
public class AdminTeamController {

    private final AdminProjectManager adminProjectManager;

    @GetMapping("/list/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public TeamListingResponse retrieveWorkspaceProjects(@PathVariable String workspaceId) {
        return adminProjectManager.retrieveWorkspaceProjects(workspaceId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamResponse initializeProject(@Valid @RequestBody TeamInitializeRequest teamInitializeRequest) {
        return adminProjectManager.initializeProject(teamInitializeRequest);
    }

    @PutMapping("/{teamId}/name")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse renameProject(@PathVariable String teamId,
                                   @Valid @RequestBody AdminTeamRenameRequest adminTeamRenameRequest) {
        return adminProjectManager.renameProject(teamId, adminTeamRenameRequest);
    }

    @DeleteMapping("/{teamId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse deleteProject(@PathVariable String teamId) {
        return adminProjectManager.deleteProject(teamId);
    }

    @GetMapping("/{teamId}/member/list")
    @ResponseStatus(HttpStatus.OK)
    public TeamMemberListingResponse retrieveProjectMembers(@PathVariable String teamId,
                                                         @RequestParam(required = false, defaultValue = "0") Integer page) {
        return adminProjectManager.retrieveProjectMembers(teamId, page);
    }

    @PostMapping("/{teamId}/member")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse addProjectMember(@PathVariable String teamId,
                                      @Valid @RequestBody AdminTeamMemberAddRequest adminTeamMemberAddRequest) {
        return adminProjectManager.addProjectMember(teamId, adminTeamMemberAddRequest);
    }

    @DeleteMapping("/member/{teamMemberId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeProjectMember(@PathVariable String teamMemberId) {
        return adminProjectManager.removeProjectMember(teamMemberId);
    }
}
