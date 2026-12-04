package co.jinear.core.task;

import co.jinear.core.converter.task.TaskDatesUpdateVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.task.TaskUpdateManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.request.task.TaskAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskUpdateTitleRequest;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.MilestoneRetrieveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.task.TaskUpdateService;
import co.jinear.core.service.task.collaborator.TaskCollaboratorService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskUpdateManagerAccessTest {

    private static final String CALLER = "caller";
    private static final String NEW_ASSIGNEE = "new-assignee";

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final WorkspaceValidator workspaceValidator = Mockito.mock(WorkspaceValidator.class);
    private final TeamAccessValidator teamAccessValidator = Mockito.mock(TeamAccessValidator.class);
    private final TaskAccessValidator taskAccessValidator = Mockito.mock(TaskAccessValidator.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TaskUpdateService taskUpdateService = Mockito.mock(TaskUpdateService.class);
    private final TaskTeamVisibilityMaskService taskTeamVisibilityMaskService = Mockito.mock(TaskTeamVisibilityMaskService.class);
    private final TaskUpdateManager taskUpdateManager = new TaskUpdateManager(
            sessionInfoService,
            workspaceValidator,
            teamAccessValidator,
            taskAccessValidator,
            taskRetrieveService,
            taskUpdateService,
            Mockito.mock(TaskActivityService.class),
            Mockito.mock(TopicRetrieveService.class),
            Mockito.mock(TaskDatesUpdateVoConverter.class),
            Mockito.mock(AccountRetrieveService.class),
            Mockito.mock(PassiveService.class),
            Mockito.mock(ProjectRetrieveService.class),
            Mockito.mock(MilestoneRetrieveService.class),
            Mockito.mock(TaskCollaboratorService.class),
            taskTeamVisibilityMaskService);

    private final TaskDto task = new TaskDto();

    @BeforeEach
    void setUp() {
        task.setTaskId("task-1");
        task.setWorkspaceId("workspace-1");
        task.setTeamId("team-1");
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
        Mockito.when(taskRetrieveService.retrieve("task-1")).thenReturn(task);
    }

    @Test
    void anAccountWithoutTaskAccessCannotChangeTheTitle() {
        Mockito.doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(CALLER, task);
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("new title");

        assertThatThrownBy(() -> taskUpdateManager.updateTaskTitle("task-1", request)).isInstanceOf(NoAccessException.class);
        Mockito.verifyNoInteractions(taskUpdateService);
    }

    @Test
    void aNewAssigneeMustBeATeamMemberButNeedsNoTaskVisibility() {
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        request.setAssigneeId(NEW_ASSIGNEE);

        taskUpdateManager.updateTaskAssignee("task-1", request);

        Mockito.verify(taskAccessValidator).validateTaskAccess(CALLER, task);
        Mockito.verify(taskAccessValidator, Mockito.never()).validateTaskAccess(Mockito.eq(NEW_ASSIGNEE), Mockito.any(TaskDto.class));
        Mockito.verify(workspaceValidator).validateHasAccess(NEW_ASSIGNEE, "workspace-1");
        Mockito.verify(teamAccessValidator).validateTeamMember(NEW_ASSIGNEE, "team-1");
    }

    @Test
    void aNewAssigneeWhoIsNotATeamMemberIsRefusedBeforeTheUpdate() {
        Mockito.doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamMember(NEW_ASSIGNEE, "team-1");
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        request.setAssigneeId(NEW_ASSIGNEE);

        assertThatThrownBy(() -> taskUpdateManager.updateTaskAssignee("task-1", request)).isInstanceOf(NoAccessException.class);
        Mockito.verifyNoInteractions(taskUpdateService);
    }

    @Test
    void aStatusChangeAnswersWithTheRelationsHiddenFromTheCallerMasked() {
        TaskDto taskAfterStatusChange = new TaskDto();
        UpdateTaskWorkflowDto updateTaskWorkflowDto = new UpdateTaskWorkflowDto();
        updateTaskWorkflowDto.setTaskDto(taskAfterStatusChange);
        Mockito.when(taskUpdateService.updateTaskWorkflow("task-1", "status-1")).thenReturn(updateTaskWorkflowDto);
        TaskDto taskWithHiddenRelationsMasked = new TaskDto();
        Mockito.when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(CALLER, taskAfterStatusChange)).thenReturn(taskWithHiddenRelationsMasked);

        TaskResponse response = taskUpdateManager.updateTaskWorkflowStatus("task-1", "status-1");

        assertThat(response.getTaskDto()).isSameAs(taskWithHiddenRelationsMasked);
    }
}
