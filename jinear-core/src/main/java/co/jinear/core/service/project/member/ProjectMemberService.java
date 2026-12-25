package co.jinear.core.service.project.member;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.repository.ProjectMemberRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRetrieveService projectRetrieveService;
    private final WorkspaceMemberListingService workspaceMemberListingService;
    private final ProjectMemberConverter projectMemberConverter;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final PassiveService passiveService;

    public TeamMemberDto addProjectMember(ProjectMemberAddVo projectMemberAddVo) {
        log.info("Add project member has started. projectMemberAddVo: {}", projectMemberAddVo);
        ProjectMember projectMember = projectMemberConverter.map(projectMemberAddVo);
        assignWorkspaceId(projectMemberAddVo, projectMember);
        ProjectMember saved = projectMemberRepository.saveAndFlush(projectMember);
        return projectMemberConverter.map(saved);
    }

    public String removeProjectMember(String teamMemberId) {
        log.info("Remove project member has started. teamMemberId: {}", teamMemberId);
        ProjectMember projectMember = projectMemberRetrieveService.retrieveEntity(teamMemberId);
        String passiveId = passiveService.createUserActionPassive();
        projectMember.setPassiveId(passiveId);
        projectMemberRepository.save(projectMember);
        log.info("Remove project member has completed. teamMemberId: {}, passiveId: {}", teamMemberId, passiveId);
        return passiveId;
    }

    public List<TeamMemberDto> addAllFromWorkspace(String teamId, List<String> excludeAccountIds) {
        log.info("Add all members from workspace has started for teamId: {}", teamId);
        String workspaceId = retrieveWorkspaceIdFromProjectId(teamId);
        List<WorkspaceMemberDto> workspaceMembers = workspaceMemberListingService.listAllWorkspaceMembers(workspaceId);
        List<ProjectMember> projectMembers = workspaceMembers
                .stream()
                .filter(workspaceMemberDto -> isWorkspaceMemberIsInExcludedAccountIds(excludeAccountIds, workspaceMemberDto))
                .map(workspaceMemberDto -> convertToProjectMember(teamId, workspaceMemberDto))
                .toList();
        List<TeamMemberDto> saved = projectMemberRepository.saveAll(projectMembers)
                .stream()
                .map(projectMemberConverter::map)
                .toList();
        log.info("Add all members from workspace has ended. [{}] members added to teamId: {}", saved.size(), teamId);
        return saved;
    }

    public void removeAllProjectMembershipsOfAnAccount(String accountId, String passiveId) {
        log.info("Remove all project memberships of an account has started. accountId: {}, passiveId: {}", accountId, passiveId);
        List<ProjectMember> projectMemberships = projectMemberRepository.findAllByAccountIdAndPassiveIdIsNull(accountId);
        projectMemberships.forEach(projectMember -> projectMember.setPassiveId(passiveId));
        projectMemberRepository.saveAll(projectMemberships);
    }

    public void removeAllProjectMembersOfAProject(String teamId, String passiveId) {
        log.info("Remove all project members of a project has started. teamId: {}, passiveId: {}", teamId, passiveId);
        List<ProjectMember> projectMembers = projectMemberRepository.findAllByTeamIdAndPassiveIdIsNull(teamId);
        projectMembers.forEach(projectMember -> projectMember.setPassiveId(passiveId));
        projectMemberRepository.saveAll(projectMembers);
    }

    public void removeAllProjectMembershipsOfAWorkspace(String workspaceId, String passiveId) {
        log.info("Remove all project memberships of a workspace has started. workspaceId: {}, passiveId: {}", workspaceId, passiveId);
        List<ProjectMember> projectMembers = projectMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNull(workspaceId);
        projectMembers.forEach(projectMember -> projectMember.setPassiveId(passiveId));
        projectMemberRepository.saveAll(projectMembers);
    }

    private void assignWorkspaceId(ProjectMemberAddVo projectMemberAddVo, ProjectMember projectMember) {
        String workspaceId = retrieveWorkspaceIdFromProjectId(projectMemberAddVo.getTeamId());
        projectMember.setWorkspaceId(workspaceId);
    }

    private String retrieveWorkspaceIdFromProjectId(String teamId) {
        log.info("Retrieve workspaceId from teamId has started. teamId: {}", teamId);
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        String workspaceId = teamDto.getWorkspaceId();
        log.info("Retrieve workspaceId from teamId has ended. teamId: {}, workspaceId: {}", teamId, workspaceId);
        return workspaceId;
    }

    private boolean isWorkspaceMemberIsInExcludedAccountIds(List<String> excludeAccountIds, WorkspaceMemberDto workspaceMemberDto) {
        return !excludeAccountIds.contains(workspaceMemberDto.getAccountId());
    }

    private ProjectMember convertToProjectMember(String teamId, WorkspaceMemberDto workspaceMemberDto) {
        ProjectMember projectMember = new ProjectMember();
        projectMember.setAccountId(workspaceMemberDto.getAccountId());
        projectMember.setWorkspaceId(workspaceMemberDto.getWorkspaceId());
        projectMember.setTeamId(teamId);
        return projectMember;
    }
}
