package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.team.TeamMember;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/team_member_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/team_member_repository_revert.sql")
class TeamMemberRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-tm-workspace-1";
    private static final String OTHER_WORKSPACE_ID = "jpa-tm-workspace-2";
    private static final String TEAM_A = "jpa-tm-team-a";
    private static final String TEAM_B = "jpa-tm-team-b";
    private static final String TEAM_C = "jpa-tm-team-c";
    private static final String ZEYNEP = "jpa-tm-account-zeynep";
    private static final String ALI = "jpa-tm-account-ali";
    private static final String MERT = "jpa-tm-account-mert";
    private static final String AARON = "jpa-tm-account-aaron";

    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Test
    void should_find_active_team_member_by_id() {
        Optional<TeamMember> active = teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull("jpa-tm-membership-1");
        Optional<TeamMember> removed = teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull("jpa-tm-membership-removed");

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_active_membership_by_account_and_team() {
        Optional<TeamMember> active = teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ZEYNEP, TEAM_A);
        Optional<TeamMember> removed = teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(AARON, TEAM_A);
        Optional<TeamMember> notMember = teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ALI, TEAM_A);

        assertThat(active).map(TeamMember::getTeamMemberId).contains("jpa-tm-membership-4");
        assertThat(removed).isEmpty();
        assertThat(notMember).isEmpty();
    }

    @Test
    void should_find_active_membership_by_account_workspace_and_team() {
        Optional<TeamMember> inWorkspace = teamMemberRepository.findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(MERT, WORKSPACE_ID, TEAM_A);
        Optional<TeamMember> inOtherWorkspace = teamMemberRepository.findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(MERT, OTHER_WORKSPACE_ID, TEAM_A);

        assertThat(inWorkspace).map(TeamMember::getTeamMemberId).contains("jpa-tm-membership-2");
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_page_active_members_of_team_oldest_first() {
        Page<TeamMember> firstPage = teamMemberRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(TEAM_A, PageRequest.of(0, 1));
        Page<TeamMember> secondPage = teamMemberRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(TEAM_A, PageRequest.of(1, 1));

        assertThat(firstPage.getContent()).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-2");
        assertThat(secondPage.getContent()).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-4");
        assertThat(firstPage.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_list_memberships_of_account_in_workspace_without_removed_memberships_and_removed_teams() {
        List<TeamMember> memberships = teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ZEYNEP, WORKSPACE_ID);

        assertThat(memberships).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-1", "jpa-tm-membership-4");
    }

    @Test
    void should_list_memberships_of_account_in_active_teams_of_workspace_without_archived_teams() {
        List<TeamMember> membershipsInActiveTeams = teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(ALI, WORKSPACE_ID, TeamStateType.ACTIVE);
        List<TeamMember> membershipsInAllTeams = teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ALI, WORKSPACE_ID);

        assertThat(membershipsInActiveTeams).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-3", "jpa-tm-membership-6");
        assertThat(membershipsInAllTeams).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-3", "jpa-tm-membership-6", "jpa-tm-membership-in-archived-team");
    }

    @Test
    void should_list_memberships_of_account_in_active_teams_of_workspace_without_removed_memberships_and_removed_teams() {
        List<TeamMember> membershipsInActiveTeams = teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(ZEYNEP, WORKSPACE_ID, TeamStateType.ACTIVE);

        assertThat(membershipsInActiveTeams).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-1", "jpa-tm-membership-4");
    }

    @Test
    void should_count_active_memberships_of_account_in_team() {
        Long activeCount = teamMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(ZEYNEP, TEAM_A);
        Long removedCount = teamMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(AARON, TEAM_A);

        assertThat(activeCount).isEqualTo(1L);
        assertThat(removedCount).isZero();
    }

    @Test
    void should_count_active_memberships_of_given_accounts_in_team() {
        Long count = teamMemberRepository.countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(List.of(ZEYNEP, MERT, AARON, ALI), TEAM_A);

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void should_count_active_memberships_of_account_in_team_with_role() {
        Long adminCount = teamMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(ZEYNEP, TEAM_A, TeamMemberRoleType.ADMIN);
        Long memberCount = teamMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(ZEYNEP, TEAM_A, TeamMemberRoleType.MEMBER);
        Long guestCount = teamMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(ALI, TEAM_C, TeamMemberRoleType.GUEST);

        assertThat(adminCount).isEqualTo(1L);
        assertThat(memberCount).isZero();
        assertThat(guestCount).isEqualTo(1L);
    }

    @Test
    void should_list_memberships_of_account_in_workspace_and_given_teams() {
        List<TeamMember> memberships = teamMemberRepository.findAllByWorkspaceIdAndAccountIdAndTeamIdInAndPassiveIdIsNull(WORKSPACE_ID, ALI, List.of(TEAM_B, TEAM_A));

        assertThat(memberships).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-3");
    }

    @Test
    void should_list_active_memberships_of_account_in_every_workspace() {
        List<TeamMember> memberships = teamMemberRepository.findAllByAccountIdAndPassiveIdIsNull(MERT);

        assertThat(memberships).extracting(TeamMember::getTeamMemberId)
                .containsExactlyInAnyOrder("jpa-tm-membership-2", "jpa-tm-membership-other-workspace");
    }

    @Test
    void should_list_active_memberships_of_account_in_active_teams_oldest_first() {
        List<TeamMember> memberships = teamMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ZEYNEP);

        assertThat(memberships).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-1", "jpa-tm-membership-4");
    }

    @Test
    void should_list_active_members_of_team() {
        List<TeamMember> members = teamMemberRepository.findAllByTeamIdAndPassiveIdIsNull(TEAM_A);

        assertThat(members).extracting(TeamMember::getTeamMemberId).containsExactlyInAnyOrder("jpa-tm-membership-2", "jpa-tm-membership-4");
    }

    @Test
    void should_list_active_members_of_workspace() {
        List<TeamMember> members = teamMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNull(OTHER_WORKSPACE_ID);

        assertThat(members).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-other-workspace");
    }

    @Test
    void should_order_members_of_teams_by_team_and_then_username_without_removed_memberships() {
        Page<TeamMember> membersOfTeams = teamMemberRepository.findAllInTeamsOfWorkspaceOrderedByTeamAndUsername(WORKSPACE_ID, List.of(TEAM_A, TEAM_B), PageRequest.of(0, 10));

        assertThat(membersOfTeams.getContent())
                .extracting(TeamMember::getTeamMemberId)
                .containsExactly("jpa-tm-membership-2", "jpa-tm-membership-4", "jpa-tm-membership-3", "jpa-tm-membership-1");
        assertThat(membersOfTeams.getTotalElements()).isEqualTo(4);
    }

    @Test
    void should_keep_order_and_count_every_membership_on_a_partial_page() {
        Page<TeamMember> firstPage = teamMemberRepository.findAllInTeamsOfWorkspaceOrderedByTeamAndUsername(WORKSPACE_ID, List.of(TEAM_A, TEAM_B), PageRequest.of(0, 2));

        assertThat(firstPage.getContent()).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-2", "jpa-tm-membership-4");
        assertThat(firstPage.getTotalElements()).isEqualTo(4);
    }

    @Test
    void should_leave_out_teams_not_asked_for_and_teams_of_other_workspaces() {
        Page<TeamMember> onlyTeamC = teamMemberRepository.findAllInTeamsOfWorkspaceOrderedByTeamAndUsername(WORKSPACE_ID, List.of(TEAM_C), PageRequest.of(0, 10));
        Page<TeamMember> teamOfWorkspaceInOtherWorkspace = teamMemberRepository.findAllInTeamsOfWorkspaceOrderedByTeamAndUsername(OTHER_WORKSPACE_ID, List.of(TEAM_A), PageRequest.of(0, 10));

        assertThat(onlyTeamC.getContent()).extracting(TeamMember::getTeamMemberId).containsExactly("jpa-tm-membership-6");
        assertThat(teamOfWorkspaceInOtherWorkspace.getContent()).isEmpty();
    }
}
