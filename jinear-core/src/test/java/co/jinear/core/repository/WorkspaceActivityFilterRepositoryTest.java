package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.repository.criteriabuilder.WorkspaceActivityCriteriaBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Import({WorkspaceActivityFilterRepository.class, WorkspaceActivityCriteriaBuilder.class})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_activity_filter_repository_add.sql", config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/workspace_activity_filter_repository_revert.sql", config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
class WorkspaceActivityFilterRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-waf-workspace-1";
    private static final String TEAM_ONE_ID = "jpa-waf-team-1";
    private static final String TEAM_TWO_ID = "jpa-waf-team-2";
    private static final String ACCOUNT_ID = "jpa-waf-account";
    private static final String MEMBER_ACCOUNT_ID = "jpa-waf-member";

    @Autowired
    private WorkspaceActivityFilterRepository workspaceActivityFilterRepository;

    @BeforeEach
    void dropTypeCheckConstraintThatLiquibaseSchemaDoesNotHave() {
        List<?> checkConstraintNames = testEntityManager.getEntityManager()
                .createNativeQuery("select constraint_name from information_schema.table_constraints where table_name = 'workspace_activity' and constraint_type = 'CHECK'")
                .getResultList();
        checkConstraintNames.forEach(this::dropConstraint);
        insertActivityWithTypeFromALaterRelease();
    }

    @Test
    void should_leave_out_row_with_type_from_a_later_release() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleTeamMap(TEAM_ONE_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-known");
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void should_leave_out_row_made_passive_for_a_rollback() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleTeamMap(TEAM_ONE_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).doesNotContain("jpa-waf-rolled-back");
    }

    @Test
    void should_return_no_activity_when_account_has_no_teams() {
        WorkspaceActivityFilterVo filterVo = buildFilter(Map.of());

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void should_return_activities_of_every_visible_team_newest_first_without_other_workspaces() {
        Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS,
                List.of(buildMembership(TEAM_ONE_ID, TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS),
                        buildMembership(TEAM_TWO_ID, TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task", "jpa-waf-team-2", "jpa-waf-known");
        assertThat(page.getTotalElements()).isEqualTo(3);
    }

    @Test
    void should_filter_by_task_ids() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleTeamMap(TEAM_TWO_ID));
        filterVo.setTaskIds(List.of("jpa-waf-task"));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task");
    }

    @Test
    void should_return_every_activity_of_team_with_restricted_task_visibility_to_admin() {
        Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task", "jpa-waf-team-2");
    }

    @Test
    void should_return_only_activities_of_own_tasks_of_team_with_restricted_task_visibility_to_member() {
        Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task");
    }

    @Test
    void should_return_no_activity_to_member_of_restricted_team_who_owns_and_is_assigned_to_nothing() {
        Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void should_cap_page_size_and_report_total_of_every_match() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleTeamMap(TEAM_TWO_ID));
        filterVo.setSize(1);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task");
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    private void insertActivityWithTypeFromALaterRelease() {
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into workspace_activity (workspace_activity_id, workspace_id, team_id, activity_type, performed_by, related_object_id, idate) values ('jpa-waf-from-later-release', 'jpa-waf-workspace-1', 'jpa-waf-team-1', 'TYPE_FROM_A_LATER_RELEASE', 'jpa-waf-account', 'jpa-waf-object', timestamp '2026-01-01 11:00:00')")
                .executeUpdate();
    }

    private void dropConstraint(Object constraintName) {
        testEntityManager.getEntityManager()
                .createNativeQuery("alter table workspace_activity drop constraint \"" + constraintName + "\"")
                .executeUpdate();
    }

    private WorkspaceActivityFilterVo buildFilter(Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap) {
        WorkspaceActivityFilterVo filterVo = new WorkspaceActivityFilterVo();
        filterVo.setWorkspaceId(WORKSPACE_ID);
        filterVo.setTeamMemberMap(teamMemberMap);
        return filterVo;
    }

    private Map<TeamTaskVisibilityType, List<TeamMemberDto>> visibleTeamMap(String teamId) {
        TeamMemberDto membership = buildMembership(teamId, TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS);
        return Map.of(TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, List.of(membership));
    }

    private TeamMemberDto buildMembership(String teamId, TeamMemberRoleType role, TeamTaskVisibilityType taskVisibility) {
        return buildMembership(teamId, role, taskVisibility, ACCOUNT_ID);
    }

    private TeamMemberDto buildMembership(String teamId, TeamMemberRoleType role, TeamTaskVisibilityType taskVisibility, String accountId) {
        TeamDto team = new TeamDto();
        team.setTeamId(teamId);
        team.setTaskVisibility(taskVisibility);
        TeamMemberDto membership = new TeamMemberDto();
        membership.setAccountId(accountId);
        membership.setTeamId(teamId);
        membership.setRole(role);
        membership.setTeam(team);
        return membership;
    }

    private List<String> activityIds(Page<WorkspaceActivity> page) {
        return page.getContent().stream()
                .map(WorkspaceActivity::getWorkspaceActivityId)
                .toList();
    }
}
