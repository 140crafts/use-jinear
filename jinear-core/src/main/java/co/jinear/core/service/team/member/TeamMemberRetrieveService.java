package co.jinear.core.service.team.member;

import co.jinear.core.converter.team.TeamMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.team.TeamMember;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.repository.TeamMemberRepository;
import co.jinear.core.system.NormalizeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeamMemberRetrieveService {

    private final TeamMemberRepository teamMemberRepository;
    private final TeamMemberConverter teamMemberConverter;

    public TeamMember retrieveEntity(String teamMemberId) {
        log.info("Retrieve team member has started. teamMemberId: {}", teamMemberId);
        return teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(teamMemberId)
                .orElseThrow(NotFoundException::new);
    }

    public TeamMemberDto retrieve(String teamMemberId) {
        log.info("Retrieve team member has started. teamMemberId: {}", teamMemberId);
        return teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(teamMemberId)
                .map(teamMemberConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public TeamMemberDto retrieve(String accountId, String teamId) {
        log.info("Retrieve team member has started. accountId: {}, teamId: {}", accountId, teamId);
        return teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(accountId, teamId)
                .map(teamMemberConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<TeamMemberDto> retrieveOptional(String accountId, String teamId) {
        log.info("Retrieve team member optional has started. accountId: {}, teamId: {}", accountId, teamId);
        return teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(accountId, teamId)
                .map(teamMemberConverter::map);
    }

    public List<TeamMemberDto> retrieveAllTeamMembershipsOfAnAccount(String accountId) {
        log.info("Retrieve all team memberships of an account has started. accountId: {}", accountId);
        return teamMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(accountId).stream()
                .map(teamMemberConverter::map)
                .toList();
    }

    public List<TeamMemberDto> retrieveAllTeamMembershipsOfAnAccount(String accountId, String workspaceId) {
        log.info("Retrieve all team memberships of an account has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(accountId, workspaceId).stream()
                .map(teamMemberConverter::map)
                .toList();
    }

    public List<String> retrieveAllTeamIdsOfAnAccount(String accountId, String workspaceId) {
        log.info("Retrieve all team ids of an account has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(accountId, workspaceId).stream()
                .map(TeamMember::getTeamId)
                .toList();
    }

    public List<TeamMemberDto> retrieveAllTeamMembershipsOfAnAccountInActiveTeams(String accountId, String workspaceId) {
        log.info("Retrieve all team memberships of an account in active teams has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return retrieveAllTeamMembershipEntitiesOfAnAccountInActiveTeams(accountId, workspaceId).stream()
                .map(teamMemberConverter::map)
                .toList();
    }

    public List<String> retrieveAllTeamIdsOfAnAccountInActiveTeams(String accountId, String workspaceId) {
        log.info("Retrieve all team ids of an account in active teams has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return retrieveAllTeamMembershipEntitiesOfAnAccountInActiveTeams(accountId, workspaceId).stream()
                .map(TeamMember::getTeamId)
                .toList();
    }

    private List<TeamMember> retrieveAllTeamMembershipEntitiesOfAnAccountInActiveTeams(String accountId, String workspaceId) {
        return teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(accountId, workspaceId, TeamStateType.ACTIVE);
    }

    public boolean isAccountTeamMember(String accountId, String teamId) {
        log.info("Is account team member has started. accountId: {}, teamId: {}", accountId, teamId);
        return teamMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(accountId, teamId) > 0L;
    }

    public boolean isAllTeamMember(List<String> accountIds, String teamId) {
        log.info("Is all team member has started. accountId: {}, teamId: {}", accountIds, teamId);
        return teamMemberRepository.countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(accountIds, teamId) == accountIds.size();
    }

    public boolean isAccountHasRoleInTeam(String accountId, String teamId, TeamMemberRoleType role) {
        log.info("Is account has role in team has started.. accountId: {}, teamId: {}, role: {}", accountId, teamId, role);
        return teamMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(accountId, teamId, role) > 0L;
    }

    public List<TeamMemberDto> retrieveMemberships(String workspaceId, String accountId, List<String> teamIds) {
        log.info("Retrieve memberships has started. workspaceId: {}, accountId: {}, teamIds: {}", workspaceId, accountId, NormalizeHelper.listToString(teamIds));
        return teamMemberRepository.findAllByWorkspaceIdAndAccountIdAndTeamIdInAndPassiveIdIsNull(workspaceId, accountId, teamIds)
                .stream()
                .map(teamMemberConverter::map)
                .toList();
    }

    public Optional<TeamMemberDto> retrieveMembership(String workspaceId, String teamId, String accountId) {
        log.info("Retrieve memberships has started. workspaceId: {}, teamId: {}, accountId: {}", workspaceId, teamId, accountId);
        return teamMemberRepository.findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(accountId, workspaceId, teamId)
                .map(teamMemberConverter::map);
    }
}
