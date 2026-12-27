package co.jinear.core.service.project.member;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.repository.ProjectMemberRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import jakarta.transaction.Transactional;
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

    @Transactional
    public ProjectMemberDto addProjectMember(ProjectMemberAddVo projectMemberAddVo) {
        log.info("Add project member has started. projectMemberAddVo: {}", projectMemberAddVo);
        ProjectMember projectMember = projectMemberConverter.map(projectMemberAddVo);
        assignWorkspaceId(projectMemberAddVo, projectMember);
        ProjectMember saved = projectMemberRepository.saveAndFlush(projectMember);
        projectMemberRepository.placeNewMembershipsOfProjectLast(projectMemberAddVo.getProjectId());
        return projectMemberConverter.map(saved);
    }

    public String removeProjectMember(String projectMemberId) {
        log.info("Remove project member has started. projectMemberId: {}", projectMemberId);
        ProjectMember projectMember = projectMemberRetrieveService.retrieveEntity(projectMemberId);
        String passiveId = passiveService.createUserActionPassive();
        projectMember.setPassiveId(passiveId);
        projectMemberRepository.save(projectMember);
        log.info("Remove project member has completed. projectMemberId: {}, passiveId: {}", projectMemberId, passiveId);
        return passiveId;
    }

    public void changeStarOfProjectMembership(String accountId, String projectId, boolean isStarred) {
        log.info("Change star of project membership has started. accountId: {}, projectId: {}, isStarred: {}", accountId, projectId, isStarred);
        ProjectMember projectMember = projectMemberRetrieveService.retrieveEntity(accountId, projectId);
        projectMember.setIsStarred(isStarred);
        projectMemberRepository.save(projectMember);
    }

    @Transactional
    public List<ProjectMemberDto> addAllFromWorkspace(String projectId, List<String> excludeAccountIds) {
        log.info("Add all members from workspace has started for projectId: {}", projectId);
        String workspaceId = retrieveWorkspaceIdFromProjectId(projectId);
        List<WorkspaceMemberDto> workspaceMembers = workspaceMemberListingService.listAllWorkspaceMembers(workspaceId);
        List<ProjectMember> projectMembers = workspaceMembers
                .stream()
                .filter(workspaceMemberDto -> isWorkspaceMemberIsInExcludedAccountIds(excludeAccountIds, workspaceMemberDto))
                .map(workspaceMemberDto -> convertToProjectMember(projectId, workspaceMemberDto))
                .toList();
        List<ProjectMemberDto> saved = projectMemberRepository.saveAll(projectMembers)
                .stream()
                .map(projectMemberConverter::map)
                .toList();
        projectMemberRepository.placeNewMembershipsOfProjectLast(projectId);
        log.info("Add all members from workspace has ended. [{}] members added to projectId: {}", saved.size(), projectId);
        return saved;
    }

    public void removeAllProjectMembershipsOfAnAccount(String accountId, String passiveId) {
        log.info("Remove all project memberships of an account has started. accountId: {}, passiveId: {}", accountId, passiveId);
        List<ProjectMember> projectMemberships = projectMemberRepository.findAllByAccountIdAndPassiveIdIsNull(accountId);
        projectMemberships.forEach(projectMember -> projectMember.setPassiveId(passiveId));
        projectMemberRepository.saveAll(projectMemberships);
    }

    public void removeAllProjectMembersOfAProject(String projectId, String passiveId) {
        log.info("Remove all project members of a project has started. projectId: {}, passiveId: {}", projectId, passiveId);
        List<ProjectMember> projectMembers = projectMemberRepository.findAllByProjectIdAndPassiveIdIsNull(projectId);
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
        String workspaceId = retrieveWorkspaceIdFromProjectId(projectMemberAddVo.getProjectId());
        projectMember.setWorkspaceId(workspaceId);
    }

    private String retrieveWorkspaceIdFromProjectId(String projectId) {
        log.info("Retrieve workspaceId from projectId has started. projectId: {}", projectId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        String workspaceId = projectDto.getWorkspaceId();
        log.info("Retrieve workspaceId from projectId has ended. projectId: {}, workspaceId: {}", projectId, workspaceId);
        return workspaceId;
    }

    private boolean isWorkspaceMemberIsInExcludedAccountIds(List<String> excludeAccountIds, WorkspaceMemberDto workspaceMemberDto) {
        return !excludeAccountIds.contains(workspaceMemberDto.getAccountId());
    }

    private ProjectMember convertToProjectMember(String projectId, WorkspaceMemberDto workspaceMemberDto) {
        ProjectMember projectMember = new ProjectMember();
        projectMember.setAccountId(workspaceMemberDto.getAccountId());
        projectMember.setWorkspaceId(workspaceMemberDto.getWorkspaceId());
        projectMember.setProjectId(projectId);
        projectMember.setRole(ProjectMemberRoleType.MEMBER);
        return projectMember;
    }
}
