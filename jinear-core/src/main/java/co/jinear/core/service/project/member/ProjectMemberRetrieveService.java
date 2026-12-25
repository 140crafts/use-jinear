package co.jinear.core.service.project.member;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.repository.ProjectMemberRepository;
import co.jinear.core.system.NormalizeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberRetrieveService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectMemberConverter projectMemberConverter;

    public ProjectMember retrieveEntity(String teamMemberId) {
        log.info("Retrieve project member has started. teamMemberId: {}", teamMemberId);
        return projectMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(teamMemberId)
                .orElseThrow(NotFoundException::new);
    }

    public TeamMemberDto retrieve(String teamMemberId) {
        log.info("Retrieve project member has started. teamMemberId: {}", teamMemberId);
        return projectMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(teamMemberId)
                .map(projectMemberConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public TeamMemberDto retrieve(String accountId, String teamId) {
        log.info("Retrieve project member has started. accountId: {}, teamId: {}", accountId, teamId);
        return projectMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(accountId, teamId)
                .map(projectMemberConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<TeamMemberDto> retrieveOptional(String accountId, String teamId) {
        log.info("Retrieve project member optional has started. accountId: {}, teamId: {}", accountId, teamId);
        return projectMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(accountId, teamId)
                .map(projectMemberConverter::map);
    }

    public List<TeamMemberDto> retrieveAllProjectMembershipsOfAnAccount(String accountId) {
        log.info("Retrieve all project memberships of an account has started. accountId: {}", accountId);
        return projectMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(accountId).stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public List<TeamMemberDto> retrieveAllProjectMembershipsOfAnAccount(String accountId, String workspaceId) {
        log.info("Retrieve all project memberships of an account has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(accountId, workspaceId).stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public List<String> retrieveAllProjectIdsOfAnAccount(String accountId, String workspaceId) {
        log.info("Retrieve all project ids of an account has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(accountId, workspaceId).stream()
                .map(ProjectMember::getTeamId)
                .toList();
    }

    public List<TeamMemberDto> retrieveAllProjectMembershipsOfAnAccountInActiveProjects(String accountId, String workspaceId) {
        log.info("Retrieve all project memberships of an account in active projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return retrieveAllProjectMembershipEntitiesOfAnAccountInActiveProjects(accountId, workspaceId).stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public List<String> retrieveAllProjectIdsOfAnAccountInActiveProjects(String accountId, String workspaceId) {
        log.info("Retrieve all project ids of an account in active projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return retrieveAllProjectMembershipEntitiesOfAnAccountInActiveProjects(accountId, workspaceId).stream()
                .map(ProjectMember::getTeamId)
                .toList();
    }

    private List<ProjectMember> retrieveAllProjectMembershipEntitiesOfAnAccountInActiveProjects(String accountId, String workspaceId) {
        return projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(accountId, workspaceId, ProjectStateType.ACTIVE);
    }

    public boolean isAccountProjectMember(String accountId, String teamId) {
        log.info("Is account project member has started. accountId: {}, teamId: {}", accountId, teamId);
        return projectMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(accountId, teamId) > 0L;
    }

    public boolean isAllProjectMember(List<String> accountIds, String teamId) {
        log.info("Is all project member has started. accountId: {}, teamId: {}", accountIds, teamId);
        return projectMemberRepository.countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(accountIds, teamId) == accountIds.size();
    }

    public boolean isAccountHasRoleInProject(String accountId, String teamId, ProjectMemberRoleType role) {
        log.info("Is account has role in project has started.. accountId: {}, teamId: {}, role: {}", accountId, teamId, role);
        return projectMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(accountId, teamId, role) > 0L;
    }

    public List<TeamMemberDto> retrieveMemberships(String workspaceId, String accountId, List<String> teamIds) {
        log.info("Retrieve memberships has started. workspaceId: {}, accountId: {}, teamIds: {}", workspaceId, accountId, NormalizeHelper.listToString(teamIds));
        return projectMemberRepository.findAllByWorkspaceIdAndAccountIdAndTeamIdInAndPassiveIdIsNull(workspaceId, accountId, teamIds)
                .stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public Optional<TeamMemberDto> retrieveMembership(String workspaceId, String teamId, String accountId) {
        log.info("Retrieve memberships has started. workspaceId: {}, teamId: {}, accountId: {}", workspaceId, teamId, accountId);
        return projectMemberRepository.findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(accountId, workspaceId, teamId)
                .map(projectMemberConverter::map);
    }
}
