package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskAccessValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OWNER_ID = "owner-1";
    private static final String ASSIGNEE_ID = "assignee-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TASK_ID = "task-1";

    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskProjectVisibilityTypeAccessValidator taskProjectVisibilityTypeAccessValidator;
    @Mock
    private WorkspaceValidator workspaceValidator;

    private TaskAccessValidator taskAccessValidator;

    @BeforeEach
    void setUp() {
        taskAccessValidator = new TaskAccessValidator(
                taskRetrieveService,
                projectMemberRetrieveService,
                taskProjectVisibilityTypeAccessValidator,
                workspaceValidator
        );
    }

    @Test
    void should_pass_when_team_member_can_see_task_in_its_team() {
        TaskDto taskDto = buildTaskDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));

        taskAccessValidator.validateTaskAccess(ACCOUNT_ID, taskDto);

        InOrder inOrder = inOrder(workspaceValidator, projectMemberRetrieveService, taskProjectVisibilityTypeAccessValidator);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID);
        inOrder.verify(taskProjectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_read_plain_task_before_validation_when_task_id_is_given() {
        TaskDto taskDto = buildTaskDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));

        taskAccessValidator.validateTaskAccess(ACCOUNT_ID, TASK_ID);

        InOrder inOrder = inOrder(taskRetrieveService, workspaceValidator, projectMemberRetrieveService, taskProjectVisibilityTypeAccessValidator);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID);
        inOrder.verify(taskProjectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_is_not_in_task_workspace() {
        TaskDto taskDto = buildTaskDto();
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskAccessValidator.validateTaskAccess(ACCOUNT_ID, taskDto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectMemberRetrieveService, taskProjectVisibilityTypeAccessValidator);
    }

    @Test
    void should_throw_exception_when_account_is_not_in_task_team() {
        TaskDto taskDto = buildTaskDto();
        taskDto.setOwnerId(ACCOUNT_ID);
        taskDto.setAssignedTo(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskAccessValidator.validateTaskAccess(ACCOUNT_ID, taskDto))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");

        verifyNoInteractions(taskProjectVisibilityTypeAccessValidator);
    }

    @Test
    void should_throw_exception_when_team_visibility_hides_task_from_account() {
        TaskDto taskDto = buildTaskDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));
        doThrow(new NoAccessException()).when(taskProjectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID);

        assertThatThrownBy(() -> taskAccessValidator.validateTaskAccess(ACCOUNT_ID, taskDto))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_have_access_when_team_visibility_shows_task_to_team_member() {
        TaskDto taskDto = buildTaskDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));
        when(taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID)).thenReturn(true);

        boolean hasTaskAccess = taskAccessValidator.hasTaskAccess(ACCOUNT_ID, taskDto);

        assertThat(hasTaskAccess).isTrue();
    }

    @Test
    void should_have_no_access_when_team_visibility_hides_task_from_team_member() {
        TaskDto taskDto = buildTaskDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));
        when(taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID)).thenReturn(false);

        boolean hasTaskAccess = taskAccessValidator.hasTaskAccess(ACCOUNT_ID, taskDto);

        assertThat(hasTaskAccess).isFalse();
    }

    @Test
    void should_have_no_access_when_account_is_not_in_task_team() {
        when(workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        boolean hasTaskAccess = taskAccessValidator.hasTaskAccess(ACCOUNT_ID, buildTaskDto());

        assertThat(hasTaskAccess).isFalse();
        verifyNoInteractions(taskProjectVisibilityTypeAccessValidator);
    }

    @Test
    void should_have_no_access_when_account_is_not_in_task_workspace() {
        when(workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        boolean hasTaskAccess = taskAccessValidator.hasTaskAccess(ACCOUNT_ID, buildTaskDto());

        assertThat(hasTaskAccess).isFalse();
        verifyNoInteractions(projectMemberRetrieveService, taskProjectVisibilityTypeAccessValidator);
    }

    private TaskDto buildTaskDto() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setTeamId(TEAM_ID);
        taskDto.setOwnerId(OWNER_ID);
        taskDto.setAssignedTo(ASSIGNEE_ID);
        return taskDto;
    }
}
