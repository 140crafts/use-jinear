package co.jinear.core.team;

import co.jinear.core.model.entity.team.TeamMember;
import co.jinear.core.repository.TeamMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackages = "co.jinear.core.model.entity")
@EnableJpaRepositories(basePackages = "co.jinear.core.repository",
        includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = TeamMemberRepository.class))
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.liquibase.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:team-member-members-of-teams;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class TeamMemberRepositoryMembersOfTeamsTest {

    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void twoTeamsInTheWorkspaceAndOneTeamInAnotherWorkspace() {
        entityManager.getEntityManager().createNativeQuery("set referential_integrity false").executeUpdate();
        account("account-zeynep", "zeynep");
        account("account-ali", "ali");
        account("account-mert", "mert");
        account("account-removed", "aaron");
        membership("membership-1", "account-zeynep", "ws-1", "team-b", null);
        membership("membership-2", "account-mert", "ws-1", "team-a", null);
        membership("membership-3", "account-ali", "ws-1", "team-b", null);
        membership("membership-4", "account-zeynep", "ws-1", "team-a", null);
        membership("membership-5", "account-removed", "ws-1", "team-a", "passive-1");
        membership("membership-6", "account-ali", "ws-1", "team-c", null);
        membership("membership-7", "account-mert", "ws-2", "team-b", null);
        entityManager.flush();
        entityManager.clear();
    }

    private void account(String accountId, String username) {
        entityManager.getEntityManager()
                .createNativeQuery("insert into account (account_id, idate) values (?, current_timestamp)")
                .setParameter(1, accountId)
                .executeUpdate();
        entityManager.getEntityManager()
                .createNativeQuery("insert into username (username_id, related_object_id, related_object_type, username, idate) values (?, ?, 'ACCOUNT', ?, current_timestamp)")
                .setParameter(1, "username-of-" + accountId)
                .setParameter(2, accountId)
                .setParameter(3, username)
                .executeUpdate();
    }

    private void membership(String teamMemberId, String accountId, String workspaceId, String teamId, String passiveId) {
        entityManager.getEntityManager()
                .createNativeQuery("insert into team_member (team_member_id, account_id, workspace_id, team_id, role, passive_id, idate) values (?, ?, ?, ?, 1, ?, current_timestamp)")
                .setParameter(1, teamMemberId)
                .setParameter(2, accountId)
                .setParameter(3, workspaceId)
                .setParameter(4, teamId)
                .setParameter(5, passiveId)
                .executeUpdate();
    }

    @Test
    void theMembersOfTheGivenTeamsInTheWorkspaceComeByTeamAndThenByUsernameWithoutRemovedMemberships() {
        Page<TeamMember> membersOfTeams = teamMemberRepository.findAllInTeamsOfWorkspaceOrderedByTeamAndUsername("ws-1", List.of("team-a", "team-b"), PageRequest.of(0, 10));

        assertThat(membersOfTeams.getContent())
                .extracting(TeamMember::getTeamMemberId)
                .containsExactly("membership-2", "membership-4", "membership-3", "membership-1");
        assertThat(membersOfTeams.getTotalElements()).isEqualTo(4);
    }

    @Test
    void aFullPageKeepsTheOrderAndCountsEveryMembership() {
        Page<TeamMember> firstPage = teamMemberRepository.findAllInTeamsOfWorkspaceOrderedByTeamAndUsername("ws-1", List.of("team-a", "team-b"), PageRequest.of(0, 2));

        assertThat(firstPage.getContent()).extracting(TeamMember::getTeamMemberId).containsExactly("membership-2", "membership-4");
        assertThat(firstPage.getTotalElements()).isEqualTo(4);
    }
}
