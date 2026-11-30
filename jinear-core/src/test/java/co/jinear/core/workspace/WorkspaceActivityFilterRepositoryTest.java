package co.jinear.core.workspace;

import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.repository.WorkspaceActivityFilterRepository;
import co.jinear.core.repository.criteriabuilder.WorkspaceActivityCriteriaBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackages = "co.jinear.core.model.entity")
@EnableJpaRepositories(basePackages = "co.jinear.core.repository.oauth")
@Import({WorkspaceActivityFilterRepository.class, WorkspaceActivityCriteriaBuilder.class})
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.liquibase.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:workspace-activity-filter;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class WorkspaceActivityFilterRepositoryTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";

    @Autowired
    private WorkspaceActivityFilterRepository workspaceActivityFilterRepository;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void dropTheTypeCheckThatTheLiquibaseSchemaDoesNotHave() {
        List<?> checkConstraintNames = entityManager.getEntityManager()
                .createNativeQuery("select constraint_name from information_schema.table_constraints where table_name = 'workspace_activity' and constraint_type = 'CHECK'")
                .getResultList();
        checkConstraintNames.forEach(this::dropConstraint);
    }

    private void dropConstraint(Object constraintName) {
        entityManager.getEntityManager()
                .createNativeQuery("alter table workspace_activity drop constraint \"" + constraintName + "\"")
                .executeUpdate();
    }

    private void activity(String activityId, String workspaceId, String activityType, String passiveId) {
        entityManager.getEntityManager()
                .createNativeQuery("insert into workspace_activity (workspace_activity_id, workspace_id, team_id, activity_type, performed_by, related_object_id, passive_id, idate) values (?, ?, ?, ?, 'account-1', 'object-1', ?, current_timestamp)")
                .setParameter(1, activityId)
                .setParameter(2, workspaceId)
                .setParameter(3, TEAM_ID)
                .setParameter(4, activityType)
                .setParameter(5, passiveId)
                .executeUpdate();
    }

    private WorkspaceActivityFilterVo filterFor(Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap) {
        WorkspaceActivityFilterVo filterVo = new WorkspaceActivityFilterVo();
        filterVo.setWorkspaceId(WORKSPACE_ID);
        filterVo.setTeamMemberMap(teamMemberMap);
        return filterVo;
    }

    private Map<TeamTaskVisibilityType, List<TeamMemberDto>> memberOfVisibleTeam() {
        TeamDto team = new TeamDto();
        team.setTeamId(TEAM_ID);
        team.setTaskVisibility(TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS);
        TeamMemberDto membership = new TeamMemberDto();
        membership.setAccountId("account-1");
        membership.setTeamId(TEAM_ID);
        membership.setRole(TeamMemberRoleType.MEMBER);
        membership.setTeam(team);
        return Map.of(TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, List.of(membership));
    }

    private List<String> activityIds(Page<WorkspaceActivity> page) {
        return page.getContent().stream()
                .map(WorkspaceActivity::getWorkspaceActivityId)
                .toList();
    }

    @Test
    void aRowWithATypeFromALaterReleaseIsLeftOut() {
        activity("known", WORKSPACE_ID, "TASK_UPDATE_TOPIC", null);
        activity("from-later-release", WORKSPACE_ID, "TYPE_FROM_A_LATER_RELEASE", null);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterFor(memberOfVisibleTeam()));

        assertThat(activityIds(page)).containsExactly("known");
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void aRowMadePassiveForARollbackIsLeftOut() {
        activity("known", WORKSPACE_ID, "TASK_UPDATE_TOPIC", null);
        activity("rolled-back", WORKSPACE_ID, "TASK_UPDATE_TOPIC", "v0.1.1689-rollback");

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterFor(memberOfVisibleTeam()));

        assertThat(activityIds(page)).containsExactly("known");
    }

    @Test
    void anAccountWithoutTeamsGetsNoActivity() {
        activity("own-workspace", WORKSPACE_ID, "TASK_UPDATE_TOPIC", null);
        activity("other-workspace", "workspace-2", "TASK_UPDATE_TOPIC", null);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterFor(Map.of()));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }
}
