package co.jinear.core.repository;

import co.jinear.core.model.entity.team.TeamMember;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TeamMemberRepository extends JpaRepository<TeamMember, String> {

    Optional<TeamMember> findByTeamMemberIdAndPassiveIdIsNull(String teamMemberId);

    Optional<TeamMember> findByAccountIdAndTeamIdAndPassiveIdIsNull(String accountId, String teamId);

    Optional<TeamMember> findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(String accountId, String workspaceId, String teamId);

    Page<TeamMember> findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(String teamId, Pageable pageable);

    List<TeamMember> findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(String accountId, String workspaceId);

    List<TeamMember> findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(String accountId, String workspaceId, TeamStateType teamState);

    Long countAllByAccountIdAndTeamIdAndPassiveIdIsNull(String accountId, String teamId);

    Long countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(List<String> accountIds, String teamId);

    Long countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(String accountId, String teamId, TeamMemberRoleType role);

    List<TeamMember> findAllByWorkspaceIdAndAccountIdAndTeamIdInAndPassiveIdIsNull(String workspaceId, String accountId, List<String> teamId);

    List<TeamMember> findAllByAccountIdAndPassiveIdIsNull(String accountId);

    List<TeamMember> findAllByAccountIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(String accountId);

    List<TeamMember> findAllByTeamIdAndPassiveIdIsNull(String teamId);

    List<TeamMember> findAllByWorkspaceIdAndPassiveIdIsNull(String workspaceId);

    @Query("""
            select teamMember from TeamMember teamMember
                left join teamMember.account account
                left join account.username accountUsername
            where teamMember.workspaceId = :workspaceId
                and teamMember.teamId in :teamIds
                and teamMember.passiveId is null
            order by teamMember.teamId asc, accountUsername.username asc, teamMember.teamMemberId asc
            """)
    Page<TeamMember> findAllInTeamsOfWorkspaceOrderedByTeamAndUsername(@Param("workspaceId") String workspaceId,
                                                                       @Param("teamIds") List<String> teamIds,
                                                                       Pageable pageable);
}
