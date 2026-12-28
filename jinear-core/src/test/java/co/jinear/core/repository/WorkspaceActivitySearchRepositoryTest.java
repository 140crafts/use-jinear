package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import co.jinear.core.repository.criteriabuilder.WorkspaceActivityCriteriaBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import({WorkspaceActivitySearchRepository.class, WorkspaceActivityCriteriaBuilder.class})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_activity_search_repository_add.sql", config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/workspace_activity_search_repository_revert.sql", config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
class WorkspaceActivitySearchRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-was-workspace-1";
    private static final String VIEWER_ACCOUNT_ID = "jpa-was-viewer";
    private static final String OPEN_PROJECT_ID = "jpa-was-project-open";
    private static final String RESTRICTED_PROJECT_ID = "jpa-was-project-restricted";

    @Autowired
    private WorkspaceActivitySearchRepository workspaceActivitySearchRepository;

    @BeforeEach
    void dropTypeCheckConstraintThatLiquibaseSchemaDoesNotHave() {
        List<?> checkConstraintNames = testEntityManager.getEntityManager()
                .createNativeQuery("select constraint_name from information_schema.table_constraints where table_name = 'workspace_activity' and constraint_type = 'CHECK'")
                .getResultList();
        checkConstraintNames.forEach(this::dropConstraint);
        insertActivityWithTypeFromALaterReleasePerformedByViewer();
    }

    @Test
    void should_return_types_of_activities_performed_by_account_or_about_account() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).contains(WorkspaceActivityType.NOTE_INITIALIZED, WorkspaceActivityType.PROJECT_MEMBER_REMOVED);
    }

    @Test
    void should_leave_out_activity_of_draft_note_of_another_account() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).doesNotContain(WorkspaceActivityType.NOTE_TITLE_CHANGED);
    }

    @Test
    void should_return_types_of_activities_of_materials_the_account_can_read() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).contains(
                WorkspaceActivityType.MATERIAL_FOLDER_INITIALIZED,
                WorkspaceActivityType.MATERIAL_ACCESS_TYPE_CHANGED,
                WorkspaceActivityType.MATERIAL_ACCESS_GIVEN,
                WorkspaceActivityType.MATERIAL_PARENT_MATERIAL_CHANGED,
                WorkspaceActivityType.MATERIAL_DELETED);
    }

    @Test
    void should_leave_out_activities_of_owner_only_material_of_another_account_and_of_grained_material_with_revoked_access() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).doesNotContain(WorkspaceActivityType.MATERIAL_NAME_CHANGED, WorkspaceActivityType.MATERIAL_ACCESS_REVOKED);
    }

    @Test
    void should_return_types_of_activities_of_notebooks_the_account_can_read() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).contains(
                WorkspaceActivityType.NOTEBOOK_INITIALIZED,
                WorkspaceActivityType.NOTEBOOK_DESCRIPTION_CHANGED,
                WorkspaceActivityType.NOTEBOOK_MEMBER_ADDED,
                WorkspaceActivityType.NOTE_DELETED);
    }

    @Test
    void should_leave_out_activities_of_private_notebook_of_another_account_and_of_shared_notebook_without_active_membership() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).doesNotContain(
                WorkspaceActivityType.NOTEBOOK_TITLE_CHANGED,
                WorkspaceActivityType.NOTE_TAG_INITIALIZED,
                WorkspaceActivityType.NOTEBOOK_MEMBER_REMOVED,
                WorkspaceActivityType.NOTEBOOK_VISIBILITY_CHANGED);
    }

    @Test
    void should_return_types_of_project_activities_without_task_only_for_projects_of_account() {
        ProjectMemberDto openProjectMembership = buildMembership(OPEN_PROJECT_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        ProjectMemberDto restrictedProjectMembership = buildMembership(RESTRICTED_PROJECT_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of(openProjectMembership, restrictedProjectMembership));

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types)
                .contains(WorkspaceActivityType.TOPIC_INITIALIZED, WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_INITIALIZED)
                .doesNotContain(WorkspaceActivityType.TOPIC_DELETED);
    }

    @Test
    void should_return_types_of_every_task_activity_of_project_where_tasks_are_visible_to_all_project_members() {
        ProjectMemberDto openProjectMembership = buildMembership(OPEN_PROJECT_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of(openProjectMembership));

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types)
                .contains(WorkspaceActivityType.TASK_INITIALIZED)
                .doesNotContain(WorkspaceActivityType.TASK_CLOSED);
    }

    @Test
    void should_return_types_of_only_owned_or_assigned_task_activities_to_member_of_project_with_restricted_task_visibility() {
        ProjectMemberDto restrictedProjectMembership = buildMembership(RESTRICTED_PROJECT_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of(restrictedProjectMembership));

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types)
                .contains(WorkspaceActivityType.EDIT_TASK_DESC, WorkspaceActivityType.TASK_CHANGE_ASSIGNEE)
                .doesNotContain(WorkspaceActivityType.EDIT_TASK_TITLE);
    }

    @Test
    void should_return_types_of_every_task_activity_to_admin_of_project_with_restricted_task_visibility() {
        ProjectMemberDto restrictedProjectAdminMembership = buildMembership(RESTRICTED_PROJECT_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of(restrictedProjectAdminMembership));

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).contains(WorkspaceActivityType.EDIT_TASK_TITLE, WorkspaceActivityType.EDIT_TASK_DESC, WorkspaceActivityType.TASK_CHANGE_ASSIGNEE);
    }

    @Test
    void should_return_types_of_activities_of_whole_workspace_only_for_member_and_task_custom_field_domains() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types)
                .contains(WorkspaceActivityType.WORKSPACE_MEMBER_JOINED, WorkspaceActivityType.TASK_CUSTOM_FIELD_INITIALIZED)
                .doesNotContain(WorkspaceActivityType.TASK_NEW_COMMENT);
    }

    @Test
    void should_return_only_types_that_need_no_project_when_account_has_no_project() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).containsExactlyInAnyOrder(
                WorkspaceActivityType.NOTE_INITIALIZED,
                WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED,
                WorkspaceActivityType.PROJECT_MEMBER_REMOVED,
                WorkspaceActivityType.MATERIAL_FOLDER_INITIALIZED,
                WorkspaceActivityType.MATERIAL_ACCESS_TYPE_CHANGED,
                WorkspaceActivityType.MATERIAL_ACCESS_GIVEN,
                WorkspaceActivityType.MATERIAL_PARENT_MATERIAL_CHANGED,
                WorkspaceActivityType.MATERIAL_DELETED,
                WorkspaceActivityType.NOTEBOOK_INITIALIZED,
                WorkspaceActivityType.NOTEBOOK_DESCRIPTION_CHANGED,
                WorkspaceActivityType.NOTEBOOK_MEMBER_ADDED,
                WorkspaceActivityType.NOTE_DELETED,
                WorkspaceActivityType.WORKSPACE_MEMBER_JOINED,
                WorkspaceActivityType.TASK_CUSTOM_FIELD_INITIALIZED);
    }

    @Test
    void should_return_types_of_every_material_notebook_and_project_activity_without_task_to_workspace_admin_or_owner() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceAdminOrOwner();

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).contains(
                WorkspaceActivityType.MATERIAL_NAME_CHANGED,
                WorkspaceActivityType.MATERIAL_ACCESS_REVOKED,
                WorkspaceActivityType.NOTEBOOK_TITLE_CHANGED,
                WorkspaceActivityType.NOTE_TAG_INITIALIZED,
                WorkspaceActivityType.NOTEBOOK_MEMBER_REMOVED,
                WorkspaceActivityType.NOTEBOOK_VISIBILITY_CHANGED,
                WorkspaceActivityType.TOPIC_INITIALIZED,
                WorkspaceActivityType.TOPIC_DELETED,
                WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_INITIALIZED);
    }

    @Test
    void should_leave_out_draft_notes_of_other_accounts_and_tasks_of_projects_without_membership_for_workspace_admin_or_owner() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceAdminOrOwner();

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).doesNotContain(
                WorkspaceActivityType.NOTE_TITLE_CHANGED,
                WorkspaceActivityType.TASK_INITIALIZED,
                WorkspaceActivityType.TASK_CLOSED,
                WorkspaceActivityType.EDIT_TASK_TITLE,
                WorkspaceActivityType.TASK_NEW_COMMENT);
    }

    @Test
    void should_leave_out_row_made_passive_for_a_rollback_and_row_of_another_workspace() {
        ProjectMemberDto openProjectMembership = buildMembership(OPEN_PROJECT_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of(openProjectMembership));

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).doesNotContain(WorkspaceActivityType.CHECKLIST_INITIALIZED, WorkspaceActivityType.CHECKLIST_REMOVED);
    }

    @Test
    void should_leave_out_type_from_a_later_release_and_return_each_type_one_time() {
        ProjectMemberDto openProjectMembership = buildMembership(OPEN_PROJECT_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of(openProjectMembership));

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types)
                .contains(WorkspaceActivityType.TOPIC_INITIALIZED)
                .doesNotContainNull()
                .doesNotHaveDuplicates();
    }

    @Test
    void should_return_only_types_of_activities_created_after_given_date() {
        WorkspaceActivity workspaceMemberJoinedActivity = testEntityManager.find(WorkspaceActivity.class, "jpa-was-workspace-member-joined");
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());
        searchVo.setCreatedDateAfter(workspaceMemberJoinedActivity.getCreatedDate());

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).containsExactlyInAnyOrder(WorkspaceActivityType.TASK_CUSTOM_FIELD_INITIALIZED, WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED);
    }

    @Test
    void should_leave_out_activities_of_given_session_and_keep_activities_without_session() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());
        searchVo.setPerformedBySessionIdToLeaveOut("jpa-was-session-1");

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types)
                .contains(WorkspaceActivityType.NOTE_INITIALIZED)
                .doesNotContain(WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED);
    }

    @Test
    void should_keep_activities_of_other_sessions_when_a_session_is_left_out() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());
        searchVo.setPerformedBySessionIdToLeaveOut("jpa-was-session-2");

        List<WorkspaceActivityType> types = workspaceActivitySearchRepository.searchDistinctTypes(searchVo);

        assertThat(types).contains(WorkspaceActivityType.NOTE_INITIALIZED, WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED);
    }

    private void insertActivityWithTypeFromALaterReleasePerformedByViewer() {
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into workspace_activity (workspace_activity_id, workspace_id, activity_type, performed_by, related_object_id, idate) values ('jpa-was-from-later-release', 'jpa-was-workspace-1', 'TYPE_FROM_A_LATER_RELEASE', 'jpa-was-viewer', 'jpa-was-object', timestamp '2026-01-01 11:00:00')")
                .executeUpdate();
    }

    private void dropConstraint(Object constraintName) {
        testEntityManager.getEntityManager()
                .createNativeQuery("alter table workspace_activity drop constraint \"" + constraintName + "\"")
                .executeUpdate();
    }

    private WorkspaceActivitySearchVo buildSearchOfWorkspaceMember(List<ProjectMemberDto> projectMembershipsOfAccount) {
        WorkspaceActivitySearchVo searchVo = new WorkspaceActivitySearchVo();
        searchVo.setWorkspaceId(WORKSPACE_ID);
        searchVo.setAccountIdPerspective(VIEWER_ACCOUNT_ID);
        searchVo.setAccountWorkspaceAdminOrOwner(false);
        searchVo.setProjectMembershipsOfAccount(projectMembershipsOfAccount);
        return searchVo;
    }

    private WorkspaceActivitySearchVo buildSearchOfWorkspaceAdminOrOwner() {
        WorkspaceActivitySearchVo searchVo = buildSearchOfWorkspaceMember(List.of());
        searchVo.setAccountWorkspaceAdminOrOwner(true);
        return searchVo;
    }

    private ProjectMemberDto buildMembership(String projectId, ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        ProjectDto project = new ProjectDto();
        project.setProjectId(projectId);
        project.setTaskVisibility(taskVisibility);
        ProjectMemberDto membership = new ProjectMemberDto();
        membership.setAccountId(VIEWER_ACCOUNT_ID);
        membership.setProjectId(projectId);
        membership.setRole(role);
        membership.setProject(project);
        return membership;
    }
}
