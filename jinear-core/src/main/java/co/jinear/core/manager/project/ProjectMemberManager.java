package co.jinear.core.manager.project;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamMembershipsResponse;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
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

    public BaseResponse addProjectMember(AddTeamMemberRequest addTeamMemberRequest) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamDto teamDto = projectRetrieveService.retrieveProject(addTeamMemberRequest.getTeamId());
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, teamDto.getWorkspaceId(), teamDto.getTeamId());
        validateProjectExistenceAndState(teamDto.getWorkspaceId(), addTeamMemberRequest);
        ProjectMemberAddVo projectMemberAddVo = projectMemberConverter.map(addTeamMemberRequest);
        TeamMemberDto teamMemberDto = projectMemberService.addProjectMember(projectMemberAddVo);
        projectMemberActivityService.initializeProjectMemberAddedActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public BaseResponse kickProjectMember(String teamMemberId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamMemberDto teamMemberDto = projectMemberRetrieveService.retrieve(teamMemberId);
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, teamMemberDto.getWorkspaceId(), teamMemberDto.getTeamId());
        log.info("Kick project member has started. currentAccountId: {}", accountId);
        String passiveId = projectMemberService.removeProjectMember(teamMemberId);
        passiveService.assignOwnership(passiveId, accountId);
        projectMemberActivityService.initializeProjectMemberRemovedActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public BaseResponse joinProject(String teamId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        workspaceValidator.validateHasAccess(accountId, teamDto.getWorkspaceId());
        validateJoinMethodAndAccess(accountId, teamDto);
        ProjectMemberAddVo projectMemberAddVo = ProjectMemberAddVo.builder().teamId(teamId).accountId(accountId).role(ProjectMemberRoleType.MEMBER).build();
        TeamMemberDto teamMemberDto = projectMemberService.addProjectMember(projectMemberAddVo);
        projectMemberActivityService.initializeProjectMemberJoinedActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public BaseResponse leaveProject(String teamId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamMemberDto teamMemberDto = projectMemberRetrieveService.retrieve(accountId, teamId);
        log.info("Leave project has started. currentAccountId: {}", accountId);
        String passiveId = projectMemberService.removeProjectMember(teamMemberDto.getTeamMemberId());
        passiveService.assignOwnership(passiveId, accountId);
        projectMemberActivityService.initializeProjectMemberLeftActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public TeamMemberListingResponse retrieveProjectMembers(String teamId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(accountId, teamId);
        log.info("Retrieve project members has started. teamId: {}, page: {}, accountId: {}", teamId, page, accountId);
        Page<TeamMemberDto> teamMemberDtoPage = projectMemberListingService.retrieveProjectMembers(teamId, page);
        return mapToResponse(teamMemberDtoPage);
    }

    public TeamMemberListingResponse retrieveMembersOfProjectInWorkspace(String workspaceId, String teamId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(accountId, workspaceId, teamId);
        log.info("Retrieve members of project in workspace has started. workspaceId: {}, teamId: {}, page: {}, accountId: {}", workspaceId, teamId, page, accountId);
        Page<TeamMemberDto> membersOfProject = projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(workspaceId, List.of(teamId), page);
        return mapToResponse(membersOfProject);
    }

    public TeamMemberListingResponse retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(String workspaceId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve members of every project of current account in workspace has started. workspaceId: {}, page: {}, accountId: {}", workspaceId, page, accountId);
        List<String> teamIdsOfCurrentAccount = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(accountId, workspaceId)
                .stream()
                .map(TeamMemberDto::getTeamId)
                .toList();
        Page<TeamMemberDto> membersOfProjects = projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(workspaceId, teamIdsOfCurrentAccount, page);
        return mapToResponse(membersOfProjects);
    }

    public TeamMembershipsResponse retrieveMemberships(String workspaceId) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve memberships has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        List<TeamMemberDto> teamMemberDtos = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(accountId, workspaceId);
        return mapResponse(teamMemberDtos);
    }

    private void validateProjectExistenceAndState(String workspaceId, AddTeamMemberRequest addTeamMemberRequest) {
        boolean existsAndActive = projectRetrieveService.checkProjectExistenceWithState(workspaceId, addTeamMemberRequest.getTeamId(), ProjectStateType.ACTIVE);
        if (Boolean.FALSE.equals(existsAndActive)) {
            throw new BusinessException();
        }
    }

    private TeamMembershipsResponse mapResponse(List<TeamMemberDto> teamMemberDtos) {
        TeamMembershipsResponse teamMembershipsResponse = new TeamMembershipsResponse();
        teamMembershipsResponse.setTeamMemberDtoList(teamMemberDtos);
        return teamMembershipsResponse;
    }

    private TeamMemberListingResponse mapToResponse(Page<TeamMemberDto> teamMemberDtoPage) {
        TeamMemberListingResponse teamMemberListingResponse = new TeamMemberListingResponse();
        teamMemberListingResponse.setTeamMemberDtoList(new PageDto<>(teamMemberDtoPage));
        return teamMemberListingResponse;
    }

    private void validateJoinMethodAndAccess(String accountId, TeamDto teamDto) {
        if (FROM_PROJECT_ADMIN.equals(teamDto.getJoinMethod())) {
            workspaceValidator.validateWorkspaceRoles(accountId, teamDto.getWorkspaceId(), List.of(WorkspaceAccountRoleType.ADMIN, WorkspaceAccountRoleType.OWNER));
        }
    }
}
