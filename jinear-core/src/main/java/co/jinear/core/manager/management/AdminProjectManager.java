package co.jinear.core.manager.management;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.request.management.AdminProjectMemberAddRequest;
import co.jinear.core.model.request.management.AdminProjectRenameRequest;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.response.project.ProjectResponse;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.project.ProjectDeleteService;
import co.jinear.core.service.project.ProjectInitializeService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.ProjectUpdateService;
import co.jinear.core.service.project.member.ProjectMemberListingService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.converter.project.ProjectInitializeVoConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminProjectManager {

    private final SessionInfoService sessionInfoService;
    private final ProjectRetrieveService projectRetrieveService;
    private final ProjectInitializeService projectInitializeService;
    private final ProjectInitializeVoConverter projectInitializeVoConverter;
    private final ProjectUpdateService projectUpdateService;
    private final ProjectDeleteService projectDeleteService;
    private final ProjectMemberListingService projectMemberListingService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final ProjectMemberService projectMemberService;
    private final WorkspaceRetrieveService workspaceRetrieveService;
    private final WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    private final WorkspaceMemberService workspaceMemberService;
    private final AccountRetrieveService accountRetrieveService;

    public ProjectListingResponse retrieveWorkspaceProjects(String workspaceId) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin retrieve workspace projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        List<ProjectDto> projectDtoList = projectRetrieveService.retrieveWorkspaceProjects(workspaceId);
        ProjectListingResponse projectListingResponse = new ProjectListingResponse();
        projectListingResponse.setProjectDtoList(projectDtoList);
        return projectListingResponse;
    }

    public ProjectResponse initializeProject(ProjectInitializeRequest request) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin initialize project has started. accountId: {}, request: {}", accountId, request);
        workspaceRetrieveService.retrieveWorkspaceWithId(request.getWorkspaceId());
//        String workspaceOwnerAccountId = workspaceMemberRetrieveService.retrieveWorkspaceOwnerAccountId(request.getWorkspaceId());
        ProjectInitializeVo projectInitializeVo = projectInitializeVoConverter.map(request, accountId);
        ProjectDto projectDto = projectInitializeService.initializeProject(projectInitializeVo);
        ProjectResponse projectResponse = new ProjectResponse();
        projectResponse.setProjectDto(projectDto);
        return projectResponse;
    }

    public BaseResponse renameProject(String projectId, AdminProjectRenameRequest request) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin rename project has started. accountId: {}, projectId: {}, request: {}", accountId, projectId, request);
        projectUpdateService.updateProjectName(projectId, request.getName());
        return new BaseResponse();
    }

    public BaseResponse deleteProject(String projectId) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin delete project has started. accountId: {}, projectId: {}", accountId, projectId);
        projectDeleteService.deleteProject(projectId, accountId);
        return new BaseResponse();
    }

    public ProjectMemberListingResponse retrieveProjectMembers(String projectId, Integer page) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin retrieve project members has started. accountId: {}, projectId: {}, page: {}", accountId, projectId, page);
        projectRetrieveService.retrieveProject(projectId);
        Page<ProjectMemberDto> projectMemberDtoPage = projectMemberListingService.retrieveProjectMembers(projectId, page);
        ProjectMemberListingResponse projectMemberListingResponse = new ProjectMemberListingResponse();
        projectMemberListingResponse.setProjectMemberDtoList(new PageDto<>(projectMemberDtoPage));
        return projectMemberListingResponse;
    }

    public BaseResponse addProjectMember(String projectId, AdminProjectMemberAddRequest request) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin add project member has started. accountId: {}, projectId: {}, request: {}", accountId, projectId, request);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        accountRetrieveService.retrieve(request.getAccountId());
        workspaceMemberService.validateAccountWorkspaceMember(request.getAccountId(), projectDto.getWorkspaceId());
        validateAccountIsNotProjectMember(request.getAccountId(), projectId);
        ProjectMemberAddVo projectMemberAddVo = ProjectMemberAddVo.builder()
                .accountId(request.getAccountId())
                .projectId(projectId)
                .role(request.getRole())
                .build();
        projectMemberService.addProjectMember(projectMemberAddVo);
        return new BaseResponse();
    }

    public BaseResponse removeProjectMember(String projectMemberId) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin remove project member has started. accountId: {}, projectMemberId: {}", accountId, projectMemberId);
        projectMemberService.removeProjectMember(projectMemberId);
        return new BaseResponse();
    }

    private void validateAccountIsNotProjectMember(String accountId, String projectId) {
        if (projectMemberRetrieveService.isAccountProjectMember(accountId, projectId)) {
            throw new BusinessException("workspace.project.account-already-member");
        }
    }
}
