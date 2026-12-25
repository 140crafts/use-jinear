package co.jinear.core.manager.management;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.request.management.AdminTeamMemberAddRequest;
import co.jinear.core.model.request.management.AdminTeamRenameRequest;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamResponse;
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

    public TeamListingResponse retrieveWorkspaceProjects(String workspaceId) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin retrieve workspace projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        List<TeamDto> teamDtoList = projectRetrieveService.retrieveWorkspaceProjects(workspaceId);
        TeamListingResponse teamListingResponse = new TeamListingResponse();
        teamListingResponse.setTeamDtoList(teamDtoList);
        return teamListingResponse;
    }

    public TeamResponse initializeProject(TeamInitializeRequest request) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin initialize project has started. accountId: {}, request: {}", accountId, request);
        workspaceRetrieveService.retrieveWorkspaceWithId(request.getWorkspaceId());
//        String workspaceOwnerAccountId = workspaceMemberRetrieveService.retrieveWorkspaceOwnerAccountId(request.getWorkspaceId());
        ProjectInitializeVo projectInitializeVo = projectInitializeVoConverter.map(request, accountId);
        TeamDto teamDto = projectInitializeService.initializeProject(projectInitializeVo);
        TeamResponse teamResponse = new TeamResponse();
        teamResponse.setTeamDto(teamDto);
        return teamResponse;
    }

    public BaseResponse renameProject(String teamId, AdminTeamRenameRequest request) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin rename project has started. accountId: {}, teamId: {}, request: {}", accountId, teamId, request);
        projectUpdateService.updateProjectName(teamId, request.getName());
        return new BaseResponse();
    }

    public BaseResponse deleteProject(String teamId) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin delete project has started. accountId: {}, teamId: {}", accountId, teamId);
        projectDeleteService.deleteProject(teamId, accountId);
        return new BaseResponse();
    }

    public TeamMemberListingResponse retrieveProjectMembers(String teamId, Integer page) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin retrieve project members has started. accountId: {}, teamId: {}, page: {}", accountId, teamId, page);
        projectRetrieveService.retrieveProject(teamId);
        Page<TeamMemberDto> teamMemberDtoPage = projectMemberListingService.retrieveProjectMembers(teamId, page);
        TeamMemberListingResponse teamMemberListingResponse = new TeamMemberListingResponse();
        teamMemberListingResponse.setTeamMemberDtoList(new PageDto<>(teamMemberDtoPage));
        return teamMemberListingResponse;
    }

    public BaseResponse addProjectMember(String teamId, AdminTeamMemberAddRequest request) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin add project member has started. accountId: {}, teamId: {}, request: {}", accountId, teamId, request);
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        accountRetrieveService.retrieve(request.getAccountId());
        workspaceMemberService.validateAccountWorkspaceMember(request.getAccountId(), teamDto.getWorkspaceId());
        validateAccountIsNotProjectMember(request.getAccountId(), teamId);
        ProjectMemberAddVo projectMemberAddVo = ProjectMemberAddVo.builder()
                .accountId(request.getAccountId())
                .teamId(teamId)
                .role(request.getRole())
                .build();
        projectMemberService.addProjectMember(projectMemberAddVo);
        return new BaseResponse();
    }

    public BaseResponse removeProjectMember(String teamMemberId) {
        String accountId = sessionInfoService.currentAccountId();
        log.info("Admin remove project member has started. accountId: {}, teamMemberId: {}", accountId, teamMemberId);
        projectMemberService.removeProjectMember(teamMemberId);
        return new BaseResponse();
    }

    private void validateAccountIsNotProjectMember(String accountId, String teamId) {
        if (projectMemberRetrieveService.isAccountProjectMember(accountId, teamId)) {
            throw new BusinessException("workspace.team.account-already-member");
        }
    }
}
