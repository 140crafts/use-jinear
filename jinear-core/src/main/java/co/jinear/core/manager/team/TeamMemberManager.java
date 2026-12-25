package co.jinear.core.manager.team;

import co.jinear.core.converter.team.TeamMemberConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamMembershipsResponse;
import co.jinear.core.model.vo.team.member.TeamMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberActivityService;
import co.jinear.core.service.team.member.TeamMemberListingService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.team.member.TeamMemberService;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;

import static co.jinear.core.model.enumtype.team.TeamJoinMethodType.FROM_PROJECT_ADMIN;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeamMemberManager {

    private final TeamMemberListingService teamMemberListingService;
    private final SessionInfoService sessionInfoService;
    private final TeamAccessValidator teamAccessValidator;
    private final TeamRetrieveService teamRetrieveService;
    private final TeamMemberService teamMemberService;
    private final TeamMemberRetrieveService teamMemberRetrieveService;
    private final TeamMemberConverter teamMemberConverter;
    private final WorkspaceValidator workspaceValidator;
    private final PassiveService passiveService;
    private final TeamMemberActivityService teamMemberActivityService;

    public BaseResponse addTeamMember(AddTeamMemberRequest addTeamMemberRequest) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamDto teamDto = teamRetrieveService.retrieveTeam(addTeamMemberRequest.getTeamId());
        teamAccessValidator.validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, teamDto.getWorkspaceId(), teamDto.getTeamId());
        validateTeamExistenceAndState(teamDto.getWorkspaceId(), addTeamMemberRequest);
        TeamMemberAddVo teamMemberAddVo = teamMemberConverter.map(addTeamMemberRequest);
        TeamMemberDto teamMemberDto = teamMemberService.addTeamMember(teamMemberAddVo);
        teamMemberActivityService.initializeTeamMemberAddedActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public BaseResponse kickTeamMember(String teamMemberId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamMemberDto teamMemberDto = teamMemberRetrieveService.retrieve(teamMemberId);
        teamAccessValidator.validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, teamMemberDto.getWorkspaceId(), teamMemberDto.getTeamId());
        log.info("Kick team member has started. currentAccountId: {}", accountId);
        String passiveId = teamMemberService.removeTeamMember(teamMemberId);
        passiveService.assignOwnership(passiveId, accountId);
        teamMemberActivityService.initializeTeamMemberRemovedActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public BaseResponse joinTeam(String teamId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamDto teamDto = teamRetrieveService.retrieveTeam(teamId);
        workspaceValidator.validateHasAccess(accountId, teamDto.getWorkspaceId());
        validateJoinMethodAndAccess(accountId, teamDto);
        TeamMemberAddVo teamMemberAddVo = TeamMemberAddVo.builder().teamId(teamId).accountId(accountId).role(TeamMemberRoleType.MEMBER).build();
        TeamMemberDto teamMemberDto = teamMemberService.addTeamMember(teamMemberAddVo);
        teamMemberActivityService.initializeTeamMemberJoinedActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public BaseResponse leaveTeam(String teamId) {
        String accountId = sessionInfoService.currentAccountId();
        String sessionId = sessionInfoService.currentAccountSessionId();
        TeamMemberDto teamMemberDto = teamMemberRetrieveService.retrieve(accountId, teamId);
        log.info("Leave team has started. currentAccountId: {}", accountId);
        String passiveId = teamMemberService.removeTeamMember(teamMemberDto.getTeamMemberId());
        passiveService.assignOwnership(passiveId, accountId);
        teamMemberActivityService.initializeTeamMemberLeftActivity(accountId, sessionId, teamMemberDto);
        return new BaseResponse();
    }

    public TeamMemberListingResponse retrieveTeamMembers(String teamId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        teamAccessValidator.validateTeamAccess(accountId, teamId);
        log.info("Retrieve team members has started. teamId: {}, page: {}, accountId: {}", teamId, page, accountId);
        Page<TeamMemberDto> teamMemberDtoPage = teamMemberListingService.retrieveTeamMembers(teamId, page);
        return mapToResponse(teamMemberDtoPage);
    }

    public TeamMemberListingResponse retrieveMembersOfTeamInWorkspace(String workspaceId, String teamId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        teamAccessValidator.validateTeamAccess(accountId, workspaceId, teamId);
        log.info("Retrieve members of team in workspace has started. workspaceId: {}, teamId: {}, page: {}, accountId: {}", workspaceId, teamId, page, accountId);
        Page<TeamMemberDto> membersOfTeam = teamMemberListingService.retrieveMembersOfTeamsInTeamAndUsernameOrder(workspaceId, List.of(teamId), page);
        return mapToResponse(membersOfTeam);
    }

    public TeamMemberListingResponse retrieveMembersOfEveryTeamOfCurrentAccountInWorkspace(String workspaceId, int page) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve members of every team of current account in workspace has started. workspaceId: {}, page: {}, accountId: {}", workspaceId, page, accountId);
        List<String> teamIdsOfCurrentAccount = teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(accountId, workspaceId)
                .stream()
                .map(TeamMemberDto::getTeamId)
                .toList();
        Page<TeamMemberDto> membersOfTeams = teamMemberListingService.retrieveMembersOfTeamsInTeamAndUsernameOrder(workspaceId, teamIdsOfCurrentAccount, page);
        return mapToResponse(membersOfTeams);
    }

    public TeamMembershipsResponse retrieveMemberships(String workspaceId) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Retrieve memberships has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        List<TeamMemberDto> teamMemberDtos = teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(accountId, workspaceId);
        return mapResponse(teamMemberDtos);
    }

    private void validateTeamExistenceAndState(String workspaceId, AddTeamMemberRequest addTeamMemberRequest) {
        boolean existsAndActive = teamRetrieveService.checkTeamExistenceWithState(workspaceId, addTeamMemberRequest.getTeamId(), TeamStateType.ACTIVE);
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
