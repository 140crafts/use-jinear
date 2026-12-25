package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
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
    private static final String TEAM_ID = "team-1";

    private TaskProjectVisibilityTypeAccessValidator taskProjectVisibilityTypeAccessValidator;

    @BeforeEach
    void setUp() {
        taskProjectVisibilityTypeAccessValidator = new TaskProjectVisibilityTypeAccessValidator();
    }

    @Test
    void should_pass_when_member_of_team_visible_to_all_members_reads_task_of_someone_else() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_pass_when_guest_of_team_visible_to_all_members_reads_task_of_someone_else() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.GUEST, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_throw_exception_when_member_of_restricted_team_reads_task_of_someone_else() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatThrownBy(() -> taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_throw_exception_when_guest_of_restricted_team_reads_task_of_someone_else() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.GUEST, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatThrownBy(() -> taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_throw_exception_when_member_of_restricted_team_reads_task_without_owner_and_assignee() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThatThrownBy(() -> taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, null, null))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_pass_when_member_of_restricted_team_reads_own_task() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, ACCOUNT_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_pass_when_member_of_restricted_team_reads_task_assigned_to_it() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, ACCOUNT_ID);
    }

    @Test
    void should_pass_when_owner_id_differs_only_in_letter_case() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, "ACCOUNT-1", OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_pass_when_admin_of_restricted_team_reads_task_of_someone_else() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        taskProjectVisibilityTypeAccessValidator.validateTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);
    }

    @Test
    void should_return_false_when_restricted_team_hides_task_from_member() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        boolean hasTaskAccess = taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);

        assertThat(hasTaskAccess).isFalse();
    }

    @Test
    void should_return_true_when_team_shows_tasks_to_all_members() {
        TeamMemberDto teamMemberDto = buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        boolean hasTaskAccess = taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, teamMemberDto, OTHER_OWNER_ID, OTHER_ASSIGNEE_ID);

        assertThat(hasTaskAccess).isTrue();
    }

    private TeamMemberDto buildMembership(ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setTaskVisibility(taskVisibility);
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setAccountId(ACCOUNT_ID);
        teamMemberDto.setTeamId(TEAM_ID);
        teamMemberDto.setRole(role);
        teamMemberDto.setTeam(teamDto);
        return teamMemberDto;
    }
}
