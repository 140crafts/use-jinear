package co.jinear.core.service.project.member;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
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
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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

    public ProjectMemberDto addProjectMember(ProjectMemberAddVo projectMemberAddVo) {
        log.info("Add project member has started. projectMemberAddVo: {}", projectMemberAddVo);
        ProjectMember projectMember = projectMemberConverter.map(projectMemberAddVo);
        assignWorkspaceId(projectMemberAddVo, projectMember);
        ProjectMember saved = projectMemberRepository.saveAndFlush(projectMember);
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

    @Transactional
    public void changeStarOfProjectMembership(String accountId, String workspaceId, String projectId, boolean isStarred) {
        log.info("Change star of project membership has started. accountId: {}, workspaceId: {}, projectId: {}, isStarred: {}", accountId, workspaceId, projectId, isStarred);
        List<ProjectMember> memberships = projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(accountId, workspaceId);
        ProjectMember changedMembership = memberships.stream()
                .filter(membership -> projectId.equals(membership.getProjectId()))
                .findFirst()
                .orElseThrow(NotFoundException::new);
        if (changedMembership.getIsStarred().equals(isStarred)) {
            log.info("Star of project membership is already in the wanted state.");
            return;
        }
        changedMembership.setIsStarred(isStarred);
        List<ProjectMember> orderedMemberships = placeBetweenStarredAndUnstarredMemberships(memberships, changedMembership);
        IntStream.range(0, orderedMemberships.size())
                .forEach(index -> orderedMemberships.get(index).setOrder(index));
        projectMemberRepository.saveAll(orderedMemberships);
    }

    @Transactional
    public void reorderProjectMemberships(String accountId, String workspaceId, List<String> orderedProjectIds) {
        log.info("Reorder project memberships has started. accountId: {}, workspaceId: {}, projectCount: {}", accountId, workspaceId, orderedProjectIds.size());
        List<ProjectMember> memberships = projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(accountId, workspaceId);
        memberships.forEach(membership -> membership.setOrder(retrieveOrderOrNullIfNotListed(orderedProjectIds, membership)));
        projectMemberRepository.saveAll(memberships);
    }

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

    // jinear-app moves the project to the same place before the response arrives. Change both together.
    private List<ProjectMember> placeBetweenStarredAndUnstarredMemberships(List<ProjectMember> memberships, ProjectMember changedMembership) {
        Map<Boolean, List<ProjectMember>> otherMembershipsByStar = memberships.stream()
                .filter(membership -> membership != changedMembership)
                .collect(Collectors.partitioningBy(ProjectMember::getIsStarred));
        List<ProjectMember> starredMemberships = otherMembershipsByStar.get(Boolean.TRUE);
        List<ProjectMember> unstarredMemberships = otherMembershipsByStar.get(Boolean.FALSE);
        return Stream.of(starredMemberships, List.of(changedMembership), unstarredMemberships)
                .flatMap(List::stream)
                .toList();
    }

    private Integer retrieveOrderOrNullIfNotListed(List<String> orderedProjectIds, ProjectMember membership) {
        int order = orderedProjectIds.indexOf(membership.getProjectId());
        return order == -1 ? null : order;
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
        return projectMember;
    }
}
