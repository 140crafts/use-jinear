package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityRetrieveService;
import co.jinear.core.validator.task.TaskTeamVisibilityTypeAccessValidator;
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
    private static final String TEAM_ID = "team-1";
    private static final String TEAM_TAG = "jin";
    private static final Integer TAG_NO = 7;
    private static final String TASK_ID = "task-1";
    private static final String CLIENT_NAME = "Claude";

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private TaskTeamVisibilityTypeAccessValidator teamVisibilityTypeAccessValidator;
    @Mock
    private TaskTeamVisibilityMaskService taskTeamVisibilityMaskService;
    @Mock
    private WorkspaceActivityRetrieveService workspaceActivityRetrieveService;

    private TaskRetrieveManager taskRetrieveManager;

    @BeforeEach
    void setUp() {
        taskRetrieveManager = new TaskRetrieveManager(
                workspaceRetrieveService,
                teamRetrieveService,
                workspaceValidator,
                taskRetrieveService,
                sessionInfoService,
                teamMemberRetrieveService,
                teamVisibilityTypeAccessValidator,
                taskTeamVisibilityMaskService,
                workspaceActivityRetrieveService
        );
    }

    @Test
    void should_retrieve_task_by_workspace_name_and_team_tag_with_hidden_relations_masked() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TeamDto teamDto = buildTeamDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        TaskDto taskDto = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(teamRetrieveService.retrieveTeamByTag(TEAM_TAG, WORKSPACE_ID)).thenReturn(teamDto);
        when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));
        when(taskRetrieveService.retrieve(WORKSPACE_ID, TEAM_ID, TAG_NO)).thenReturn(taskDto);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto)).thenReturn(maskedTaskDto);
        when(workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID)).thenReturn(Optional.of(CLIENT_NAME));

        TaskResponse response = taskRetrieveManager.retrieveWithWorkspaceNameAndTeamTagNo(WORKSPACE_NAME, TEAM_TAG, TAG_NO);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        assertThat(response.getTaskDto().getViaClientName()).isEqualTo(CLIENT_NAME);
        InOrder inOrder = inOrder(sessionInfoService, workspaceRetrieveService, teamRetrieveService, workspaceValidator, teamMemberRetrieveService,
                taskRetrieveService, teamVisibilityTypeAccessValidator, taskTeamVisibilityMaskService, workspaceActivityRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithUsername(WORKSPACE_NAME);
        inOrder.verify(teamRetrieveService).retrieveTeamByTag(TEAM_TAG, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);
        inOrder.verify(teamMemberRetrieveService).retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID);
        inOrder.verify(taskRetrieveService).retrieve(WORKSPACE_ID, TEAM_ID, TAG_NO);
        inOrder.verify(teamVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto);
        inOrder.verify(workspaceActivityRetrieveService).retrieveNameOfClientThatCreatedTask(TASK_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_retrieval_by_team_tag_when_account_is_not_in_workspace() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TeamDto teamDto = buildTeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(teamRetrieveService.retrieveTeamByTag(TEAM_TAG, WORKSPACE_ID)).thenReturn(teamDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);

        assertThatThrownBy(() -> taskRetrieveManager.retrieveWithWorkspaceNameAndTeamTagNo(WORKSPACE_NAME, TEAM_TAG, TAG_NO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(teamMemberRetrieveService, taskRetrieveService, taskTeamVisibilityMaskService, workspaceActivityRetrieveService);
    }

    @Test
    void should_refuse_retrieval_by_team_tag_when_account_is_not_team_member() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TeamDto teamDto = buildTeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(teamRetrieveService.retrieveTeamByTag(TEAM_TAG, WORKSPACE_ID)).thenReturn(teamDto);
        when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveManager.retrieveWithWorkspaceNameAndTeamTagNo(WORKSPACE_NAME, TEAM_TAG, TAG_NO))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskRetrieveService, teamVisibilityTypeAccessValidator, taskTeamVisibilityMaskService, workspaceActivityRetrieveService);
    }

    @Test
    void should_refuse_retrieval_by_team_tag_when_task_is_hidden_from_account() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TeamDto teamDto = buildTeamDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_NAME)).thenReturn(workspaceDto);
        when(teamRetrieveService.retrieveTeamByTag(TEAM_TAG, WORKSPACE_ID)).thenReturn(teamDto);
        when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));
        when(taskRetrieveService.retrieve(WORKSPACE_ID, TEAM_ID, TAG_NO)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(teamVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID);

        assertThatThrownBy(() -> taskRetrieveManager.retrieveWithWorkspaceNameAndTeamTagNo(WORKSPACE_NAME, TEAM_TAG, TAG_NO))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskTeamVisibilityMaskService, workspaceActivityRetrieveService);
    }

    @Test
    void should_retrieve_task_by_id_with_hidden_relations_masked() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        TaskDto taskDto = buildTaskDto();
        TaskDto maskedTaskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto)).thenReturn(maskedTaskDto);
        when(workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID)).thenReturn(Optional.of(CLIENT_NAME));

        TaskResponse response = taskRetrieveManager.retrieve(TASK_ID);

        assertThat(response.getTaskDto()).isSameAs(maskedTaskDto);
        assertThat(response.getTaskDto().getViaClientName()).isEqualTo(CLIENT_NAME);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, workspaceRetrieveService, workspaceValidator, teamMemberRetrieveService,
                teamVisibilityTypeAccessValidator, taskTeamVisibilityMaskService, workspaceActivityRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskRetrieveService).retrieve(TASK_ID);
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);
        inOrder.verify(teamMemberRetrieveService).retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID);
        inOrder.verify(teamVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, teamMemberDto, OWNER_ID, ASSIGNEE_ID);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto);
        inOrder.verify(workspaceActivityRetrieveService).retrieveNameOfClientThatCreatedTask(TASK_ID);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(teamRetrieveService);
    }

    @Test
    void should_leave_client_name_empty_when_task_was_not_created_by_connected_client() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.of(teamMemberDto));
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, taskDto)).thenReturn(taskDto);
        when(workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID)).thenReturn(Optional.empty());

        TaskResponse response = taskRetrieveManager.retrieve(TASK_ID);

        assertThat(response.getTaskDto().getViaClientName()).isNull();
    }

    @Test
    void should_refuse_retrieval_by_id_when_account_is_not_team_member() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveManager.retrieve(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamVisibilityTypeAccessValidator, taskTeamVisibilityMaskService, workspaceActivityRetrieveService);
    }

    private WorkspaceDto buildWorkspaceDto() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        return workspaceDto;
    }

    private TeamDto buildTeamDto() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        return teamDto;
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
