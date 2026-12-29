package co.jinear.core.controller.management;

import co.jinear.core.manager.management.AdminProjectManager;
import co.jinear.core.model.request.management.AdminProjectMemberAddRequest;
import co.jinear.core.model.request.management.AdminProjectRenameRequest;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.response.project.ProjectResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/admin/project")
public class AdminProjectController {

    private final AdminProjectManager adminProjectManager;

    @GetMapping("/list/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public ProjectListingResponse retrieveWorkspaceProjects(@PathVariable String workspaceId) {
        return adminProjectManager.retrieveWorkspaceProjects(workspaceId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse initializeProject(@Valid @RequestBody ProjectInitializeRequest projectInitializeRequest) {
        return adminProjectManager.initializeProject(projectInitializeRequest);
    }

    @PutMapping("/{projectId}/name")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse renameProject(@PathVariable String projectId,
                                      @Valid @RequestBody AdminProjectRenameRequest adminProjectRenameRequest) {
        return adminProjectManager.renameProject(projectId, adminProjectRenameRequest);
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse deleteProject(@PathVariable String projectId) {
        return adminProjectManager.deleteProject(projectId);
    }

    @GetMapping("/{projectId}/member/list")
    @ResponseStatus(HttpStatus.OK)
    public ProjectMemberListingResponse retrieveProjectMembers(@PathVariable String projectId,
                                                            @RequestParam(required = false, defaultValue = "0") Integer page) {
        return adminProjectManager.retrieveProjectMembers(projectId, page);
    }

    @PostMapping("/{projectId}/member")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse addProjectMember(@PathVariable String projectId,
                                         @Valid @RequestBody AdminProjectMemberAddRequest adminProjectMemberAddRequest) {
        return adminProjectManager.addProjectMember(projectId, adminProjectMemberAddRequest);
    }

    @DeleteMapping("/member/{projectMemberId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeProjectMember(@PathVariable String projectMemberId) {
        return adminProjectManager.removeProjectMember(projectMemberId);
    }
}
