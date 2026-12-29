package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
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
    private static final String PROJECT_ONE_ID = "jpa-waf-project-1";
    private static final String PROJECT_TWO_ID = "jpa-waf-project-2";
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
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleProjectMap(PROJECT_ONE_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-known");
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void should_leave_out_row_with_type_that_is_not_shown_in_activity_lists() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleProjectMap(PROJECT_ONE_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).doesNotContain("jpa-waf-not-shown");
    }

    @Test
    void should_leave_out_row_made_passive_for_a_rollback() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleProjectMap(PROJECT_ONE_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).doesNotContain("jpa-waf-rolled-back");
    }

    @Test
    void should_return_no_activity_when_account_has_no_projects() {
        WorkspaceActivityFilterVo filterVo = buildFilter(Map.of());

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void should_return_activities_of_every_visible_project_newest_first_without_other_workspaces() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS,
                List.of(buildMembership(PROJECT_ONE_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS),
                        buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)));
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-2-task", "jpa-waf-project-2", "jpa-waf-known");
        assertThat(page.getTotalElements()).isEqualTo(3);
    }

    @Test
    void should_filter_by_task_ids() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleProjectMap(PROJECT_TWO_ID));
        filterVo.setTaskIds(List.of("jpa-waf-task"));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-2-task");
    }

    @Test
    void should_return_every_activity_of_project_with_restricted_task_visibility_to_admin() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)));
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-2-task", "jpa-waf-project-2");
    }

    @Test
    void should_return_only_activities_of_own_tasks_of_project_with_restricted_task_visibility_to_member() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-2-task");
    }

    @Test
    void should_return_no_activity_to_member_of_restricted_project_who_owns_and_is_assigned_to_nothing() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void should_cap_page_size_and_report_total_of_every_match() {
        WorkspaceActivityFilterVo filterVo = buildFilter(visibleProjectMap(PROJECT_TWO_ID));
        filterVo.setSize(1);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-2-task");
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_filter_by_task_owner() {
        WorkspaceActivityFilterVo ownerFilter = buildFilter(visibleProjectMap(PROJECT_TWO_ID));
        ownerFilter.setOwnerIds(List.of(MEMBER_ACCOUNT_ID));
        WorkspaceActivityFilterVo otherOwnerFilter = buildFilter(visibleProjectMap(PROJECT_TWO_ID));
        otherOwnerFilter.setOwnerIds(List.of(ACCOUNT_ID));

        Page<WorkspaceActivity> ownerPage = workspaceActivityFilterRepository.filterBy(ownerFilter);
        Page<WorkspaceActivity> otherOwnerPage = workspaceActivityFilterRepository.filterBy(otherOwnerFilter);

        assertThat(activityIds(ownerPage)).containsExactly("jpa-waf-project-2-task");
        assertThat(otherOwnerPage.getContent()).isEmpty();
    }

    @Test
    void should_filter_by_task_assignee() {
        WorkspaceActivityFilterVo assigneeFilter = buildFilter(visibleProjectMap(PROJECT_TWO_ID));
        assigneeFilter.setAssigneeIds(List.of("jpa-waf-other"));
        WorkspaceActivityFilterVo otherAssigneeFilter = buildFilter(visibleProjectMap(PROJECT_TWO_ID));
        otherAssigneeFilter.setAssigneeIds(List.of(MEMBER_ACCOUNT_ID));

        Page<WorkspaceActivity> assigneePage = workspaceActivityFilterRepository.filterBy(assigneeFilter);
        Page<WorkspaceActivity> otherAssigneePage = workspaceActivityFilterRepository.filterBy(otherAssigneeFilter);

        assertThat(activityIds(assigneePage)).containsExactly("jpa-waf-project-2-task");
        assertThat(otherAssigneePage.getContent()).isEmpty();
    }

    @Test
    void should_sort_by_creation_date_in_both_directions() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS,
                List.of(buildMembership(PROJECT_ONE_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS),
                        buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)));
        WorkspaceActivityFilterVo ascendingFilter = buildFilter(projectMemberMap);
        ascendingFilter.setTaskFilterSort(FilterSort.IDATE_ASC);
        WorkspaceActivityFilterVo descendingFilter = buildFilter(projectMemberMap);
        descendingFilter.setTaskFilterSort(FilterSort.IDATE_DESC);

        Page<WorkspaceActivity> ascendingPage = workspaceActivityFilterRepository.filterBy(ascendingFilter);
        Page<WorkspaceActivity> descendingPage = workspaceActivityFilterRepository.filterBy(descendingFilter);

        assertThat(activityIds(ascendingPage)).containsExactly("jpa-waf-known", "jpa-waf-project-2", "jpa-waf-project-2-task");
        assertThat(activityIds(descendingPage)).containsExactly("jpa-waf-project-2-task", "jpa-waf-project-2", "jpa-waf-known");
    }

    @Test
    void should_return_only_activities_of_tasks_owned_by_the_member_when_member_of_restricted_project_filters_by_owner() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);
        filterVo.setOwnerIds(List.of(ACCOUNT_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-2-task");
    }

    @Test
    void should_return_only_activities_of_tasks_assigned_to_the_member_when_member_of_restricted_project_filters_by_assignee() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, "jpa-waf-other")));
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);
        filterVo.setAssigneeIds(List.of(ACCOUNT_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-2-task");
    }

    @Test
    void should_return_no_activity_when_member_of_restricted_project_filters_by_owner_and_assignee_of_a_task_that_is_only_owned() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);
        filterVo.setOwnerIds(List.of(MEMBER_ACCOUNT_ID));
        filterVo.setAssigneeIds(List.of(MEMBER_ACCOUNT_ID));

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(page.getContent()).isEmpty();
    }

    @Test
    void should_combine_visible_and_restricted_projects() {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(
                ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS,
                List.of(buildMembership(PROJECT_ONE_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)),
                ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS,
                List.of(buildMembership(PROJECT_TWO_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, MEMBER_ACCOUNT_ID)));
        insertTaskActivityOfProjectOne();
        WorkspaceActivityFilterVo filterVo = buildFilter(projectMemberMap);

        Page<WorkspaceActivity> page = workspaceActivityFilterRepository.filterBy(filterVo);

        assertThat(activityIds(page)).containsExactly("jpa-waf-project-1-task", "jpa-waf-project-2-task");
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    private void insertTaskActivityOfProjectOne() {
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into task (task_id, workspace_id, project_id, owner_id, project_tag_no, title, idate) values ('jpa-waf-task-project-1', 'jpa-waf-workspace-1', 'jpa-waf-project-1', 'jpa-waf-account', 1, 'Task', timestamp '2026-01-01 09:00:00')")
                .executeUpdate();
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into workspace_activity (workspace_activity_id, workspace_id, project_id, task_id, activity_type, performed_by, related_object_id, idate) values ('jpa-waf-project-1-task', 'jpa-waf-workspace-1', 'jpa-waf-project-1', 'jpa-waf-task-project-1', 'TASK_UPDATE_TOPIC', 'jpa-waf-account', 'jpa-waf-object', timestamp '2026-01-01 16:00:00')")
                .executeUpdate();
    }

    private void insertActivityWithTypeFromALaterRelease() {
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into workspace_activity (workspace_activity_id, workspace_id, project_id, activity_type, performed_by, related_object_id, idate) values ('jpa-waf-from-later-release', 'jpa-waf-workspace-1', 'jpa-waf-project-1', 'TYPE_FROM_A_LATER_RELEASE', 'jpa-waf-account', 'jpa-waf-object', timestamp '2026-01-01 11:00:00')")
                .executeUpdate();
    }

    private void dropConstraint(Object constraintName) {
        testEntityManager.getEntityManager()
                .createNativeQuery("alter table workspace_activity drop constraint \"" + constraintName + "\"")
                .executeUpdate();
    }

    private WorkspaceActivityFilterVo buildFilter(Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap) {
        WorkspaceActivityFilterVo filterVo = new WorkspaceActivityFilterVo();
        filterVo.setWorkspaceId(WORKSPACE_ID);
        filterVo.setProjectMemberMap(projectMemberMap);
        return filterVo;
    }

    private Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> visibleProjectMap(String projectId) {
        ProjectMemberDto membership = buildMembership(projectId, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        return Map.of(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, List.of(membership));
    }

    private ProjectMemberDto buildMembership(String projectId, ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        return buildMembership(projectId, role, taskVisibility, ACCOUNT_ID);
    }

    private ProjectMemberDto buildMembership(String projectId, ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility, String accountId) {
        ProjectDto project = new ProjectDto();
        project.setProjectId(projectId);
        project.setTaskVisibility(taskVisibility);
        ProjectMemberDto membership = new ProjectMemberDto();
        membership.setAccountId(accountId);
        membership.setProjectId(projectId);
        membership.setRole(role);
        membership.setProject(project);
        return membership;
    }

    private List<String> activityIds(Page<WorkspaceActivity> page) {
        return page.getContent().stream()
                .map(WorkspaceActivity::getWorkspaceActivityId)
                .toList();
    }
}
