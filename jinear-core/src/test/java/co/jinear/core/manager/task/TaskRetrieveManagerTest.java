package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityRetrieveService;
import co.jinear.core.validator.task.TaskProjectVisibilityTypeAccessValidator;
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

class TaskRetrieveManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OWNER_ID = "owner-1";
    private static final String ASSIGNEE_ID = "assignee-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_NAME = "jinear";
    private static final String PROJECT_ID = "project-1";
    private static final String PROJECT_TAG = "jin";
    private static final Integer TAG_NO = 7;
    private static final String TASK_ID = "task-1";
    private static final String CLIENT_NAME = "Claude";

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskProjectVisibilityTypeAccessValidator projectVisibilityTypeAccessValidator;
    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    @Mock
    private WorkspaceActivityRetrieveService workspaceActivityRetrieveService;

    private TaskRetrieveManager taskRetrieveManager;

    @BeforeEach
    void setUp() {
        taskRetrieveManager = new TaskRetrieveManager(
                workspaceRetrieveService,
                projectRetrieveService,
                workspaceValidator,
                taskRetrieveService,
                sessionInfoService,
                projectMemberRetrieveService,
                projectVisibilityTypeAccessValidator,
                taskProjectVisibilityMaskService,
                workspaceActivityRetrieveService
        );
    }

    @Test
    void should_retrieve_task_by_workspace_name_and_project_tag_with_hidden_relations_masked() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        ProjectDto projectDto = buildProjectDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        TaskDto taskDto = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(projectRetrieveService.retrieveProjectByTag(PROJECT_TAG, WORKSPACE_ID)).thenReturn(projectDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(taskRetrieveService.retrieve(WORKSPACE_ID, PROJECT_ID, TAG_NO)).thenReturn(taskDto);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto)).thenReturn(maskedTaskDto);
        when(workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID)).thenReturn(Optional.of(CLIENT_NAME));

        TaskResponse response = taskRetrieveManager.retrieveWithWorkspaceNameAndProjectTagNo(WORKSPACE_NAME, PROJECT_TAG, TAG_NO);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        assertThat(response.getTaskDto().getViaClientName()).isEqualTo(CLIENT_NAME);
        InOrder inOrder = inOrder(sessionInfoService, workspaceRetrieveService, projectRetrieveService, workspaceValidator, projectMemberRetrieveService,
                taskRetrieveService, projectVisibilityTypeAccessValidator, taskProjectVisibilityMaskService, workspaceActivityRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithUsername(WORKSPACE_NAME);
        inOrder.verify(projectRetrieveService).retrieveProjectByTag(PROJECT_TAG, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);
        inOrder.verify(projectMemberRetrieveService).retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);
        inOrder.verify(taskRetrieveService).retrieve(WORKSPACE_ID, PROJECT_ID, TAG_NO);
        inOrder.verify(projectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verify(taskProjectVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto);
        inOrder.verify(workspaceActivityRetrieveService).retrieveNameOfClientThatCreatedTask(TASK_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_retrieval_by_project_tag_when_account_is_not_in_workspace() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        ProjectDto projectDto = buildProjectDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(projectRetrieveService.retrieveProjectByTag(PROJECT_TAG, WORKSPACE_ID)).thenReturn(projectDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);

        assertThatThrownBy(() -> taskRetrieveManager.retrieveWithWorkspaceNameAndProjectTagNo(WORKSPACE_NAME, PROJECT_TAG, TAG_NO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectMemberRetrieveService, taskRetrieveService, taskProjectVisibilityMaskService, workspaceActivityRetrieveService);
    }

    @Test
    void should_refuse_retrieval_by_project_tag_when_account_is_not_project_member() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        ProjectDto projectDto = buildProjectDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(projectRetrieveService.retrieveProjectByTag(PROJECT_TAG, WORKSPACE_ID)).thenReturn(projectDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveManager.retrieveWithWorkspaceNameAndProjectTagNo(WORKSPACE_NAME, PROJECT_TAG, TAG_NO))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskRetrieveService, projectVisibilityTypeAccessValidator, taskProjectVisibilityMaskService, workspaceActivityRetrieveService);
    }

    @Test
    void should_refuse_retrieval_by_project_tag_when_task_is_hidden_from_account() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        ProjectDto projectDto = buildProjectDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(projectRetrieveService.retrieveProjectByTag(PROJECT_TAG, WORKSPACE_ID)).thenReturn(projectDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(taskRetrieveService.retrieve(WORKSPACE_ID, PROJECT_ID, TAG_NO)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(projectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID);

        assertThatThrownBy(() -> taskRetrieveManager.retrieveWithWorkspaceNameAndProjectTagNo(WORKSPACE_NAME, PROJECT_TAG, TAG_NO))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskProjectVisibilityMaskService, workspaceActivityRetrieveService);
    }

    @Test
    void should_retrieve_task_by_id_with_hidden_relations_masked() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        TaskDto taskDto = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto)).thenReturn(maskedTaskDto);
        when(workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID)).thenReturn(Optional.of(CLIENT_NAME));

        TaskResponse response = taskRetrieveManager.retrieve(TASK_ID);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        assertThat(response.getTaskDto().getViaClientName()).isEqualTo(CLIENT_NAME);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, workspaceRetrieveService, workspaceValidator, projectMemberRetrieveService,
                projectVisibilityTypeAccessValidator, taskProjectVisibilityMaskService, workspaceActivityRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);
        inOrder.verify(projectMemberRetrieveService).retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);
        inOrder.verify(projectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verify(taskProjectVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto);
        inOrder.verify(workspaceActivityRetrieveService).retrieveNameOfClientThatCreatedTask(TASK_ID);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(projectRetrieveService);
    }

    @Test
    void should_leave_client_name_empty_when_task_was_not_created_by_connected_client() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto)).thenReturn(taskDto);
        when(workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID)).thenReturn(Optional.empty());

        TaskResponse response = taskRetrieveManager.retrieve(TASK_ID);

        assertThat(response.getTaskDto().getViaClientName()).isNull();
    }

    @Test
    void should_refuse_retrieval_by_id_when_account_is_not_project_member() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveManager.retrieve(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectVisibilityTypeAccessValidator, taskProjectVisibilityMaskService, workspaceActivityRetrieveService);
    }

    private WorkspaceDto buildWorkspaceDto() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        return workspaceDto;
    }

    private ProjectDto buildProjectDto() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        return projectDto;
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
