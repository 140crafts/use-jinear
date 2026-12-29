package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskProjectVisibilityTypeAccessValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_OWNER_ID = "owner-1";
    private static final String OTHER_ASSIGNEE_ID = "assignee-1";
    private static final String PROJECT_ID = "project-1";

    private TaskProjectVisibilityTypeAccessValidator taskProjectVisibilityTypeAccessValidator;

    @BeforeEach
    void setUp() {
        taskProjectVisibilityTypeAccessValidator = new TaskProjectVisibilityTypeAccessValidator();
    }

    @Test
    void should_pass_when_member_of_project_visible_to_all_members_reads_task_of_someone_else() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_pass_when_guest_of_project_visible_to_all_members_reads_task_of_someone_else() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.GUEST, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_throw_exception_when_member_of_restricted_project_reads_task_of_someone_else() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatThrownBy(() -> taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_throw_exception_when_guest_of_restricted_project_reads_task_of_someone_else() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.GUEST, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatThrownBy(() -> taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_throw_exception_when_member_of_restricted_project_reads_task_without_owner_and_assignee() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatThrownBy(() -> taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, null, null))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_pass_when_member_of_restricted_project_reads_own_task() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, ACCOUNT_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_pass_when_member_of_restricted_project_reads_task_assigned_to_it() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, ACCOUNT_ID);
    }

    @Test
    void should_pass_when_owner_id_differs_only_in_letter_case() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, "ACCOUNT-1", OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_pass_when_admin_of_restricted_project_reads_task_of_someone_else() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_return_false_when_restricted_project_hides_task_from_member() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        boolean hasTaskAccess = taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);

        assertThat(hasTaskAccess).isFalse();
    }

    @Test
    void should_return_true_when_project_shows_tasks_to_all_members() {
        ProjectMemberDto projectMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        boolean hasTaskAccess = taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, projectMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);

        assertThat(hasTaskAccess).isTrue();
    }

    private ProjectMemberDto buildMembership(ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setTaskVisibility(taskVisibility);
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setAccountId(ACCOUNT_ID);
        projectMemberDto.setProjectId(PROJECT_ID);
        projectMemberDto.setRole(role);
        projectMemberDto.setProject(projectDto);
        return projectMemberDto;
    }
}
