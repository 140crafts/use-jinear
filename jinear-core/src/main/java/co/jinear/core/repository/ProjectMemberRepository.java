package co.jinear.core.repository;

import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, String> {

    Optional<ProjectMember> findByProjectMemberIdAndPassiveIdIsNull(String projectMemberId);

    Optional<ProjectMember> findByAccountIdAndProjectIdAndPassiveIdIsNull(String accountId, String projectId);

    Optional<ProjectMember> findByAccountIdAndWorkspaceIdAndProjectIdAndPassiveIdIsNull(String accountId, String workspaceId, String projectId);

    Page<ProjectMember> findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateAsc(String projectId, Pageable pageable);

    List<ProjectMember> findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(String accountId, String workspaceId);

    List<ProjectMember> findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullAndProject_ProjectStateOrderByCreatedDateAsc(String accountId, String workspaceId, ProjectStateType projectState);

    Long countAllByAccountIdAndProjectIdAndPassiveIdIsNull(String accountId, String projectId);

    Long countAllByAccountIdIsInAndProjectIdAndPassiveIdIsNull(List<String> accountIds, String projectId);

    Long countAllByAccountIdAndProjectIdAndRoleAndPassiveIdIsNull(String accountId, String projectId, ProjectMemberRoleType role);

    List<ProjectMember> findAllByWorkspaceIdAndAccountIdAndProjectIdInAndPassiveIdIsNull(String workspaceId, String accountId, List<String> projectId);

    List<ProjectMember> findAllByAccountIdAndPassiveIdIsNull(String accountId);

    List<ProjectMember> findAllByAccountIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(String accountId);

    List<ProjectMember> findAllByProjectIdAndPassiveIdIsNull(String projectId);

    List<ProjectMember> findAllByWorkspaceIdAndPassiveIdIsNull(String workspaceId);

    @Query("""
            select projectMember from ProjectMember projectMember
                left join projectMember.account account
                left join account.username accountUsername
            where projectMember.workspaceId = :workspaceId
                and projectMember.projectId in :projectIds
                and projectMember.passiveId is null
            order by projectMember.projectId asc, accountUsername.username asc, projectMember.projectMemberId asc
            """)
    Page<ProjectMember> findAllInProjectsOfWorkspaceOrderedByProjectAndUsername(@Param("workspaceId") String workspaceId,
                                                                       @Param("projectIds") List<String> projectIds,
                                                                       Pageable pageable);
}
