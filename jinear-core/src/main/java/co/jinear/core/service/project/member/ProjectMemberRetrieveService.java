package co.jinear.core.service.project.member;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.member.CurrentAccountProjectMembershipDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.repository.ProjectMemberRepository;
import co.jinear.core.system.NormalizeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberRetrieveService {

    private static final Comparator<ProjectMember> STARRED_FIRST = Comparator.comparing(ProjectMember::getIsStarred, Comparator.reverseOrder());
    private static final Comparator<Integer> MEMBERSHIPS_WITHOUT_ORDER_LAST = Comparator.nullsLast(Comparator.naturalOrder());
    private static final Comparator<ProjectMember> STARRED_FIRST_THEN_IN_ORDER_OF_ACCOUNT = STARRED_FIRST.thenComparing(ProjectMember::getOrder, MEMBERSHIPS_WITHOUT_ORDER_LAST);

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectMemberConverter projectMemberConverter;

    public ProjectMember retrieveEntity(String projectMemberId) {
        log.info("Retrieve project member has started. projectMemberId: {}", projectMemberId);
        return projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull(projectMemberId)
                .orElseThrow(NotFoundException::new);
    }

    public ProjectMemberDto retrieve(String projectMemberId) {
        log.info("Retrieve project member has started. projectMemberId: {}", projectMemberId);
        return projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull(projectMemberId)
                .map(projectMemberConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public ProjectMemberDto retrieve(String accountId, String projectId) {
        log.info("Retrieve project member has started. accountId: {}, projectId: {}", accountId, projectId);
        return projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(accountId, projectId)
                .map(projectMemberConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<ProjectMemberDto> retrieveOptional(String accountId, String projectId) {
        log.info("Retrieve project member optional has started. accountId: {}, projectId: {}", accountId, projectId);
        return projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(accountId, projectId)
                .map(projectMemberConverter::map);
    }

    public List<ProjectMemberDto> retrieveAllProjectMembershipsOfAnAccount(String accountId) {
        log.info("Retrieve all project memberships of an account has started. accountId: {}", accountId);
        return projectMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(accountId).stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public List<ProjectMemberDto> retrieveAllProjectMembershipsOfAnAccount(String accountId, String workspaceId) {
        log.info("Retrieve all project memberships of an account has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(accountId, workspaceId).stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public List<CurrentAccountProjectMembershipDto> retrieveCurrentAccountProjectMembershipsInOrderOfAccount(String currentAccountId, String workspaceId) {
        log.info("Retrieve current account project memberships in order of account has started. currentAccountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        return retrieveEntitiesInOrderOfAccount(currentAccountId, workspaceId).stream()
                .map(projectMemberConverter::mapToCurrentAccountProjectMembershipDto)
                .toList();
    }

    public List<ProjectMember> retrieveEntitiesInOrderOfAccount(String accountId, String workspaceId) {
        log.info("Retrieve project member entities in order of account has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(accountId, workspaceId).stream()
                .sorted(STARRED_FIRST_THEN_IN_ORDER_OF_ACCOUNT)
                .toList();
    }

    public List<String> retrieveAllProjectIdsOfAnAccount(String accountId, String workspaceId) {
        log.info("Retrieve all project ids of an account has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(accountId, workspaceId).stream()
                .map(ProjectMember::getProjectId)
                .toList();
    }

    public List<ProjectMemberDto> retrieveAllProjectMembershipsOfAnAccountInActiveProjects(String accountId, String workspaceId) {
        log.info("Retrieve all project memberships of an account in active projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return retrieveAllProjectMembershipEntitiesOfAnAccountInActiveProjects(accountId, workspaceId).stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public List<String> retrieveAllProjectIdsOfAnAccountInActiveProjects(String accountId, String workspaceId) {
        log.info("Retrieve all project ids of an account in active projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return retrieveAllProjectMembershipEntitiesOfAnAccountInActiveProjects(accountId, workspaceId).stream()
                .map(ProjectMember::getProjectId)
                .toList();
    }

    private List<ProjectMember> retrieveAllProjectMembershipEntitiesOfAnAccountInActiveProjects(String accountId, String workspaceId) {
        return projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullAndProject_ProjectStateOrderByCreatedDateAsc(accountId, workspaceId, ProjectStateType.ACTIVE);
    }

    public boolean isAccountProjectMember(String accountId, String projectId) {
        log.info("Is account project member has started. accountId: {}, projectId: {}", accountId, projectId);
        return projectMemberRepository.countAllByAccountIdAndProjectIdAndPassiveIdIsNull(accountId, projectId) > 0L;
    }

    public boolean isAllProjectMember(List<String> accountIds, String projectId) {
        log.info("Is all project member has started. accountId: {}, projectId: {}", accountIds, projectId);
        return projectMemberRepository.countAllByAccountIdIsInAndProjectIdAndPassiveIdIsNull(accountIds, projectId) == accountIds.size();
    }

    public boolean isAccountHasRoleInProject(String accountId, String projectId, ProjectMemberRoleType role) {
        log.info("Is account has role in project has started.. accountId: {}, projectId: {}, role: {}", accountId, projectId, role);
        return projectMemberRepository.countAllByAccountIdAndProjectIdAndRoleAndPassiveIdIsNull(accountId, projectId, role) > 0L;
    }

    public List<ProjectMemberDto> retrieveMemberships(String workspaceId, String accountId, List<String> projectIds) {
        log.info("Retrieve memberships has started. workspaceId: {}, accountId: {}, projectIds: {}", workspaceId, accountId, NormalizeHelper.listToString(projectIds));
        return projectMemberRepository.findAllByWorkspaceIdAndAccountIdAndProjectIdInAndPassiveIdIsNull(workspaceId, accountId, projectIds)
                .stream()
                .map(projectMemberConverter::map)
                .toList();
    }

    public Optional<ProjectMemberDto> retrieveMembership(String workspaceId, String projectId, String accountId) {
        log.info("Retrieve memberships has started. workspaceId: {}, projectId: {}, accountId: {}", workspaceId, projectId, accountId);
        return projectMemberRepository.findByAccountIdAndWorkspaceIdAndProjectIdAndPassiveIdIsNull(accountId, workspaceId, projectId)
                .map(projectMemberConverter::map);
    }
}
