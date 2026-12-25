package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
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
    void should_leave_out_row_with_type_that_is_not_shown_in_activity_lists() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleTeamMap(TEAM_ONE_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).doesNotContain("jpa-waf-not-shown");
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
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS,
                List.of(buildMembership(TEAM_ONE_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS),
                        buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)));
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
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task", "jpa-waf-team-2");
    }

    @Test
    void should_return_only_activities_of_own_tasks_of_team_with_restricted_task_visibility_to_member() {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task");
    }

    @Test
    void should_return_no_activity_to_member_of_restricted_team_who_owns_and_is_assigned_to_nothing() {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ACCOUNT_ID)));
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

    @Test
    void should_filter_by_task_owner() {
        WorkspaceActivityFilterVo ownerFilter = buildFilter(visibleTeamMap(TEAM_TWO_ID));
        ownerFilter.setOwnerIds(List.of(MEMBER_ACCOUNT_ID));
        WorkspaceActivityFilterVo otherOwnerFilter = buildFilter(visibleTeamMap(TEAM_TWO_ID));
        otherOwnerFilter.setOwnerIds(List.of(ACCOUNT_ID));

        Page<WorkspaceActivity> ownerPage = workspaceActivityFilterRepository.filterBy(ownerFilter);
        Page<WorkspaceActivity> otherOwnerPage = workspaceActivityFilterRepository.filterBy(otherOwnerFilter);

        assertThat(activityIds(ownerPage)).containsExactly("jpa-waf-team-2-task");
        assertThat(otherOwnerPage.getContent()).isEmpty();
    }

    @Test
    void should_filter_by_task_assignee() {
        WorkspaceActivityFilterVo assigneeFilter = buildFilter(visibleTeamMap(TEAM_TWO_ID));
        assigneeFilter.setAssigneeIds(List.of("jpa-waf-other"));
        WorkspaceActivityFilterVo otherAssigneeFilter = buildFilter(visibleTeamMap(TEAM_TWO_ID));
        otherAssigneeFilter.setAssigneeIds(List.of(MEMBER_ACCOUNT_ID));

        Page<WorkspaceActivity> assigneePage = workspaceActivityFilterRepository.filterBy(assigneeFilter);
        Page<WorkspaceActivity> otherAssigneePage = workspaceActivityFilterRepository.filterBy(otherAssigneeFilter);

        assertThat(activityIds(assigneePage)).containsExactly("jpa-waf-team-2-task");
        assertThat(otherAssigneePage.getContent()).isEmpty();
    }

    @Test
    void should_sort_by_creation_date_in_both_directions() {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS,
                List.of(buildMembership(TEAM_ONE_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS),
                        buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)));
        WorkspaceActivityFilterVo ascendingFilter = buildFilter(teamMemberMap);
        ascendingFilter.setTaskFilterSort(FilterSort.IDATE_ASC);
        WorkspaceActivityFilterVo descendingFilter = buildFilter(teamMemberMap);
        descendingFilter.setTaskFilterSort(FilterSort.IDATE_DESC);

        Page<WorkspaceActivity> ascendingPage = workspaceActivityFilterRepository.filterBy(ascendingFilter);
        Page<WorkspaceActivity> descendingPage = workspaceActivityFilterRepository.filterBy(descendingFilter);

        assertThat(activityIds(ascendingPage)).containsExactly("jpa-waf-known", "jpa-waf-team-2", "jpa-waf-team-2-task");
        assertThat(activityIds(descendingPage)).containsExactly("jpa-waf-team-2-task", "jpa-waf-team-2", "jpa-waf-known");
    }

    @Test
    void should_return_only_activities_of_tasks_owned_by_the_member_when_member_of_restricted_team_filters_by_owner() {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);
        filterVo.setOwnerIds(List.of(ACCOUNT_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task");
    }

    @Test
    void should_return_only_activities_of_tasks_assigned_to_the_member_when_member_of_restricted_team_filters_by_assignee() {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, "jpa-waf-other")));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);
        filterVo.setAssigneeIds(List.of(ACCOUNT_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-2-task");
    }

    @Test
    void should_return_no_activity_when_member_of_restricted_team_filters_by_owner_and_assignee_of_a_task_that_is_only_owned() {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);
        filterVo.setOwnerIds(List.of(MEMBER_ACCOUNT_ID));
        filterVo.setAssigneeIds(List.of(MEMBER_ACCOUNT_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(page.getContent()).isEmpty();
    }

    @Test
    void should_combine_visible_and_restricted_teams() {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(
                ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS,
                List.of(buildMembership(TEAM_ONE_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)),
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(TEAM_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        insertTaskActivityOfTeamOne();
        WorkspaceActivityFilterVo filterVo = buildFilter(teamMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-team-1-task", "jpa-waf-team-2-task");
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    private void insertTaskActivityOfTeamOne() {
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into task (task_id, workspace_id, project_id, owner_id, project_tag_no, title, idate) values ('jpa-waf-task-team-1', 'jpa-waf-workspace-1', 'jpa-waf-team-1', 'jpa-waf-account', 1, 'Task', timestamp '2026-01-01 09:00:00')")
                .executeUpdate();
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into workspace_activity (workspace_activity_id, workspace_id, project_id, task_id, activity_type, performed_by, related_object_id, idate) values ('jpa-waf-team-1-task', 'jpa-waf-workspace-1', 'jpa-waf-team-1', 'jpa-waf-task-team-1', 'TASK_UPDATE_TOPIC', 'jpa-waf-account', 'jpa-waf-object', timestamp '2026-01-01 16:00:00')")
                .executeUpdate();
    }

    private void insertActivityWithTypeFromALaterRelease() {
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into workspace_activity (workspace_activity_id, workspace_id, project_id, activity_type, performed_by, related_object_id, idate) values ('jpa-waf-from-later-release', 'jpa-waf-workspace-1', 'jpa-waf-team-1', 'TYPE_FROM_A_LATER_RELEASE', 'jpa-waf-account', 'jpa-waf-object', timestamp '2026-01-01 11:00:00')")
                .executeUpdate();
    }

    private void dropConstraint(Object constraintName) {
        testEntityManager.getEntityManager()
                .createNativeQuery("alter table workspace_activity drop constraint \"" + constraintName + "\"")
                .executeUpdate();
    }

    private WorkspaceActivityFilterVo buildFilter(Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap) {
        WorkspaceActivityFilterVo filterVo = new WorkspaceActivityFilterVo();
        filterVo.setWorkspaceId(WORKSPACE_ID);
        filterVo.setTeamMemberMap(teamMemberMap);
        return filterVo;
    }

    private Map<ProjectTaskVisibilityType, List<TeamMemberDto>> visibleTeamMap(String teamId) {
        TeamMemberDto membership = buildMembership(teamId, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        return Map.of(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, List.of(membership));
    }

    private TeamMemberDto buildMembership(String teamId, ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        return buildMembership(teamId, role, taskVisibility, ACCOUNT_ID);
    }

    private TeamMemberDto buildMembership(String teamId, ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility, String accountId) {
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
