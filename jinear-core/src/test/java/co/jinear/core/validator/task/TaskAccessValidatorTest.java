package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskAccessValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OWNER_ID = "owner-1";
    private static final String ASSIGNEE_ID = "assignee-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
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
    void should_pass_when_project_member_can_see_task_in_its_project() {
        TaskDto taskDto = buildTaskDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));

        taskAccessValidator.validateTaskAccess(ACCOUNT_ID, taskDto);

        InOrder inOrder = inOrder(workspaceValidator, projectMemberRetrieveService, taskProjectVisibilityTypeAccessValidator);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);
        inOrder.verify(taskProjectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_read_plain_task_before_validation_when_task_id_is_given() {
        TaskDto taskDto = buildTaskDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));

        taskAccessValidator.validateTaskAccess(ACCOUNT_ID, TASK_ID);

        InOrder inOrder = inOrder(taskRetrieveService, workspaceValidator, projectMemberRetrieveService, taskProjectVisibilityTypeAccessValidator);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);
        inOrder.verify(taskProjectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_check_each_task_with_the_membership_in_its_own_project() {
        TaskDto taskDto = buildTaskDto();
        TaskDto taskDtoInOtherProject = buildTaskDto();
        taskDtoInOtherProject.setProjectId("project-2");
        ProjectMemberDto projectMemberDto = buildProjectMemberDto(PROJECT_ID);
        ProjectMemberDto projectMemberDtoOfOtherProject = buildProjectMemberDto("project-2");
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID, "project-2"))).thenReturn(List.of(projectMemberDto, projectMemberDtoOfOtherProject));

        taskAccessValidator.validateAccessToEachTaskOfWorkspace(ACCOUNT_ID, WORKSPACE_ID, List.of(taskDto, taskDto, taskDtoInOtherProject));

        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verify(taskProjectVisibilityTypeAccessValidator, times(2)).validateTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID);
        verify(taskProjectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDtoOfOtherProject, OWNER_ID, ASSIGNEE_ID);
    }

    @Test
    void should_refuse_all_tasks_when_account_is_not_in_the_project_of_one_task() {
        TaskDto taskDto = buildTaskDto();
        TaskDto taskDtoInOtherProject = buildTaskDto();
        taskDtoInOtherProject.setProjectId("project-2");
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID, "project-2"))).thenReturn(List.of(buildProjectMemberDto(PROJECT_ID)));

        assertThatThrownBy(() -> taskAccessValidator.validateAccessToEachTaskOfWorkspace(ACCOUNT_ID, WORKSPACE_ID, List.of(taskDto, taskDtoInOtherProject)))
                .isInstanceOf(NoAccessException.class);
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
    void should_throw_exception_when_account_is_not_in_task_project() {
        TaskDto taskDto = buildTaskDto();
        taskDto.setOwnerId(ACCOUNT_ID);
        taskDto.setAssignedTo(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskAccessValidator.validateTaskAccess(ACCOUNT_ID, taskDto))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");

        verifyNoInteractions(taskProjectVisibilityTypeAccessValidator);
    }

    @Test
    void should_throw_exception_when_project_visibility_hides_task_from_account() {
        TaskDto taskDto = buildTaskDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        doThrow(new NoAccessException()).when(taskProjectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID);

        assertThatThrownBy(() -> taskAccessValidator.validateTaskAccess(ACCOUNT_ID, taskDto))
                .isInstanceOf(NoAccessException.class)
                .hasMessage("common.error.no-access");
    }

    @Test
    void should_have_access_when_project_visibility_shows_task_to_project_member() {
        TaskDto taskDto = buildTaskDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID)).thenReturn(true);

        boolean hasTaskAccess = taskAccessValidator.hasTaskAccess(ACCOUNT_ID, taskDto);

        assertThat(hasTaskAccess).isTrue();
    }

    @Test
    void should_have_no_access_when_project_visibility_hides_task_from_project_member() {
        TaskDto taskDto = buildTaskDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(taskProjectVisibilityTypeAccessValidator.hasTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID)).thenReturn(false);

        boolean hasTaskAccess = taskAccessValidator.hasTaskAccess(ACCOUNT_ID, taskDto);

        assertThat(hasTaskAccess).isFalse();
    }

    @Test
    void should_have_no_access_when_account_is_not_in_task_project() {
        when(workspaceValidator.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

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

    private ProjectMemberDto buildProjectMemberDto(String projectId) {
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setProjectId(projectId);
        return projectMemberDto;
    }

    private TaskDto buildTaskDto() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setProjectId(PROJECT_ID);
        taskDto.setOwnerId(OWNER_ID);
        taskDto.setAssignedTo(ASSIGNEE_ID);
        return taskDto;
    }
}
