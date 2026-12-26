package co.jinear.core.repository;

import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    List<ProjectMember> findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByIsStarredDescOrderAsc(String accountId, String workspaceId);

    Optional<ProjectMember> findFirstByAccountIdAndWorkspaceIdAndPassiveIdIsNullOrderByOrderDesc(String accountId, String workspaceId);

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

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ProjectMember projectMember
                set projectMember.order = projectMember.order + 1
                    where
                        projectMember.accountId = :accountId and
                        projectMember.workspaceId = :workspaceId and
                        (:newOrder <= projectMember.order and projectMember.order < :currentOrder) and
                        projectMember.passiveId is null
                """)
    void updateOrderUpward(@Param("accountId") String accountId,
                           @Param("workspaceId") String workspaceId,
                           @Param("currentOrder") int currentOrder,
                           @Param("newOrder") int newOrder);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ProjectMember projectMember
                set projectMember.order = projectMember.order - 1
                    where
                        projectMember.accountId = :accountId and
                        projectMember.workspaceId = :workspaceId and
                        (projectMember.order > :currentOrder and projectMember.order <= :newOrder) and
                        projectMember.passiveId is null
                """)
    void updateOrderDownward(@Param("accountId") String accountId,
                             @Param("workspaceId") String workspaceId,
                             @Param("currentOrder") int currentOrder,
                             @Param("newOrder") int newOrder);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ProjectMember projectMember
                set projectMember.order = :newOrder
                    where projectMember.projectMemberId = :projectMemberId
                """)
    void updateOrder(@Param("projectMemberId") String projectMemberId,
                     @Param("newOrder") int newOrder);

    @Modifying(flushAutomatically = true)
    @Query("""
            update ProjectMember projectMember
                set projectMember.order = (
                    select coalesce(max(otherMembership.order), -1) + 1 from ProjectMember otherMembership
                        where
                            otherMembership.accountId = projectMember.accountId and
                            otherMembership.workspaceId = projectMember.workspaceId and
                            otherMembership.passiveId is null
                )
                    where
                        projectMember.projectId = :projectId and
                        projectMember.order is null and
                        projectMember.passiveId is null
                """)
    void placeNewMembershipsOfProjectLast(@Param("projectId") String projectId);
}
