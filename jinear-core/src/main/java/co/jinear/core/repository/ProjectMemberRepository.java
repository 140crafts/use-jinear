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

    Optional<ProjectMember> findByTeamMemberIdAndPassiveIdIsNull(String teamMemberId);

    Optional<ProjectMember> findByAccountIdAndTeamIdAndPassiveIdIsNull(String accountId, String teamId);

    Optional<ProjectMember> findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(String accountId, String workspaceId, String teamId);

    Page<ProjectMember> findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(String teamId, Pageable pageable);

    List<ProjectMember> findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(String accountId, String workspaceId);

    List<ProjectMember> findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(String accountId, String workspaceId, ProjectStateType teamState);

    Long countAllByAccountIdAndTeamIdAndPassiveIdIsNull(String accountId, String teamId);

    Long countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(List<String> accountIds, String teamId);

    Long countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(String accountId, String teamId, ProjectMemberRoleType role);

    List<ProjectMember> findAllByWorkspaceIdAndAccountIdAndTeamIdInAndPassiveIdIsNull(String workspaceId, String accountId, List<String> teamId);

    List<ProjectMember> findAllByAccountIdAndPassiveIdIsNull(String accountId);

    List<ProjectMember> findAllByAccountIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(String accountId);

    List<ProjectMember> findAllByTeamIdAndPassiveIdIsNull(String teamId);

    List<ProjectMember> findAllByWorkspaceIdAndPassiveIdIsNull(String workspaceId);

    @Query("""
            select teamMember from ProjectMember teamMember
                left join teamMember.account account
                left join account.username accountUsername
            where teamMember.workspaceId = :workspaceId
                and teamMember.teamId in :teamIds
                and teamMember.passiveId is null
            order by teamMember.teamId asc, accountUsername.username asc, teamMember.teamMemberId asc
            """)
    Page<ProjectMember> findAllInTeamsOfWorkspaceOrderedByTeamAndUsername(@Param("workspaceId") String workspaceId,
                                                                       @Param("teamIds") List<String> teamIds,
                                                                       Pageable pageable);
}
