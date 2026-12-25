package co.jinear.core.manager.project;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.CurrentAccountProjectMembershipDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.project.AddProjectMemberRequest;
import co.jinear.core.model.request.project.ProjectMembershipReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.CurrentAccountProjectMembershipsResponse;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.ProjectMediaService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberActivityService;
import co.jinear.core.service.project.member.ProjectMemberListingService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;

import static co.jinear.core.model.enumtype.project.ProjectJoinMethodType.FROM_PROJECT_ADMIN;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberManager {

    private final ProjectMemberListingService projectMemberListingService;
    private final SessionInfoService sessionInfoService;
    private final ProjectAccessValidator projectAccessValidator;
    private final ProjectRetrieveService projectRetrieveService;
    private final ProjectMemberService projectMemberService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final ProjectMemberConverter projectMemberConverter;
    private final WorkspaceValidator workspaceValidator;
    private final PassiveService passiveService;
    private final ProjectMemberActivityService projectMemberActivityService;
    private final ProjectMediaService projectMediaService;

    public BaseResponse addProjectMember(AddProjectMemberRequest addProjectMemberRequest) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(addProjectMemberRequest.getProjectId());
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, projectDto.getWorkspaceId(), projectDto.getProjectId());
        validateProjectExistenceAndState(projectDto.getWorkspaceId(), addProjectMemberRequest);
        ProjectMemberAddVo projectMemberAddVo = projectMemberConverter.map(addProjectMemberRequest);
        ProjectMemberDto projectMemberDto = projectMemberService.addProjectMember(projectMemberAddVo);
        projectMemberActivityService.initializeProjectMemberAddedActivity(accountId, sessionId, projectMemberDto);
        return new BaseResponse();
    }

    public BaseResponse kickProjectMember(String projectMemberId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        ProjectMemberDto projectMemberDto = projectMemberRetrieveService.retrieve(projectMemberId);
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, projectMemberDto.getWorkspaceId(), projectMemberDto.getProjectId());
        log.info("Kick project member has started. currentAccountId: {}", accountId);
        String passiveId = projectMemberService.removeProjectMember(projectMemberId);
        passiveService.assignOwnership(passiveId, accountId);
        projectMemberActivityService.initializeProjectMemberRemovedActivity(accountId, sessionId, projectMemberDto);
        return new BaseResponse();
    }

    public BaseResponse joinProject(String projectId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        workspaceValidator.validateHasAccess(accountId, projectDto.getWorkspaceId());
        validateJoinMethodAndAccess(accountId, projectDto);
        ProjectMemberAddVo projectMemberAddVo = ProjectMemberAddVo.builder().projectId(projectId).accountId(accountId).role(ProjectMemberRoleType.MEMBER).build();
        ProjectMemberDto projectMemberDto = projectMemberService.addProjectMember(projectMemberAddVo);
        projectMemberActivityService.initializeProjectMemberJoinedActivity(accountId, sessionId, projectMemberDto);
        return new BaseResponse();
    }

    public BaseResponse leaveProject(String projectId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        ProjectMemberDto projectMemberDto = projectMemberRetrieveService.retrieve(accountId, projectId);
        log.info("Leave project has started. currentAccountId: {}", accountId);
        String passiveId = projectMemberService.removeProjectMember(projectMemberDto.getProjectMemberId());
        passiveService.assignOwnership(passiveId, accountId);
        projectMemberActivityService.initializeProjectMemberLeftActivity(accountId, sessionId, projectMemberDto);
        return new BaseResponse();
    }

    public ProjectMemberListingResponse retrieveProjectMembers(String projectId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(accountId, projectId);
        log.info("Retrieve project members has started. projectId: {}, page: {}, accountId: {}", projectId, page, accountId);
        Page<ProjectMemberDto> projectMemberDtoPage = projectMemberListingService.retrieveProjectMembers(projectId, page);
        return mapToResponse(projectMemberDtoPage);
    }

    public ProjectMemberListingResponse retrieveMembersOfProjectInWorkspace(String workspaceId, String projectId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(accountId, workspaceId, projectId);
        log.info("Retrieve members of project in workspace has started. workspaceId: {}, projectId: {}, page: {}, accountId: {}", workspaceId, projectId, page, accountId);
        Page<ProjectMemberDto> membersOfProject = projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(workspaceId, List.of(projectId), page);
        return mapToResponse(membersOfProject);
    }

    public ProjectMemberListingResponse retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(String workspaceId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve members of every project of current account in workspace has started. workspaceId: {}, page: {}, accountId: {}", workspaceId, page, accountId);
        List<String> projectIdsOfCurrentAccount = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(accountId, workspaceId)
                .stream()
                .map(ProjectMemberDto::getProjectId)
                .toList();
        Page<ProjectMemberDto> membersOfProjects = projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(workspaceId, projectIdsOfCurrentAccount, page);
        return mapToResponse(membersOfProjects);
    }

    public BaseResponse starProject(String projectId) {
        return changeStarOfProject(projectId, true);
    }

    public BaseResponse unstarProject(String projectId) {
        return changeStarOfProject(projectId, false);
    }

    public BaseResponse reorderMemberships(ProjectMembershipReorderRequest projectMembershipReorderRequest) {
        String accountId = sessionInfoService.currentAccountId();
        String workspaceId = projectMembershipReorderRequest.getWorkspaceId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Reorder memberships has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        projectMemberService.reorderProjectMemberships(accountId, workspaceId, projectMembershipReorderRequest.getOrderedProjectIds());
        return new BaseResponse();
    }

    public CurrentAccountProjectMembershipsResponse retrieveMemberships(String workspaceId) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve memberships has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        List<CurrentAccountProjectMembershipDto> memberships = projectMemberRetrieveService.retrieveCurrentAccountProjectMembershipsInOrderOfAccount(accountId, workspaceId);
        List<ProjectDto> projectsOfMemberships = memberships.stream()
                .map(ProjectMemberDto::getProject)
                .toList();
        projectMediaService.fillProfilePictures(projectsOfMemberships);
        return mapResponse(memberships);
    }

    private BaseResponse changeStarOfProject(String projectId, boolean isStarred) {
        String accountId = sessionInfoService.currentAccountId();
        ProjectMemberDto projectMemberDto = projectMemberRetrieveService.retrieve(accountId, projectId);
        log.info("Change star of project has started. accountId: {}, projectId: {}, isStarred: {}", accountId, projectId, isStarred);
        projectMemberService.changeStarOfProjectMembership(accountId, projectMemberDto.getWorkspaceId(), projectId, isStarred);
        return new BaseResponse();
    }

    private void validateProjectExistenceAndState(String workspaceId, AddProjectMemberRequest addProjectMemberRequest) {
        boolean existsAndActive = projectRetrieveService.checkProjectExistenceWithState(workspaceId, addProjectMemberRequest.getProjectId(), ProjectStateType.ACTIVE);
        if (Boolean.FALSE.equals(existsAndActive)) {
            throw new BusinessException();
        }
    }

    private CurrentAccountProjectMembershipsResponse mapResponse(List<CurrentAccountProjectMembershipDto> memberships) {
        CurrentAccountProjectMembershipsResponse currentAccountProjectMembershipsResponse = new CurrentAccountProjectMembershipsResponse();
        currentAccountProjectMembershipsResponse.setCurrentAccountProjectMembershipDtoList(memberships);
        return currentAccountProjectMembershipsResponse;
    }

    private ProjectMemberListingResponse mapToResponse(Page<ProjectMemberDto> projectMemberDtoPage) {
        ProjectMemberListingResponse projectMemberListingResponse = new ProjectMemberListingResponse();
        projectMemberListingResponse.setProjectMemberDtoList(new PageDto<>(projectMemberDtoPage));
        return projectMemberListingResponse;
    }

    private void validateJoinMethodAndAccess(String accountId, ProjectDto projectDto) {
        if (FROM_PROJECT_ADMIN.equals(projectDto.getJoinMethod())) {
            workspaceValidator.validateWorkspaceRoles(accountId, projectDto.getWorkspaceId(), List.of(WorkspaceAccountRoleType.ADMIN, WorkspaceAccountRoleType.OWNER));
        }
    }
}
