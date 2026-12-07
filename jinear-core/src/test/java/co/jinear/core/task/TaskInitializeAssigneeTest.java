package co.jinear.core.task;

import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.converter.task.TaskInitializeVoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.task.TaskInitializeManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.MilestoneValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;

class TaskInitializeAssigneeTest {

    private static final String CREATOR_ID = "creator";
    private static final String ASSIGNEE_ID = "assignee";

    private final TaskInitializeService taskInitializeService = Mockito.mock(TaskInitializeService.class);
    private final TeamRetrieveService teamRetrieveService = Mockito.mock(TeamRetrieveService.class);
    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final WorkspaceValidator workspaceValidator = Mockito.mock(WorkspaceValidator.class);
    private final TeamAccessValidator teamAccessValidator = Mockito.mock(TeamAccessValidator.class);
    private final TaskInitializeVoConverter taskInitializeVoConverter = Mockito.mock(TaskInitializeVoConverter.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TaskInitializeManager manager = new TaskInitializeManager(
            taskInitializeService,
            teamRetrieveService,
            sessionInfoService,
            workspaceValidator,
            teamAccessValidator,
            taskInitializeVoConverter,
            Mockito.mock(TaskActivityService.class),
            Mockito.mock(TaskBoardAccessValidator.class),
            taskRetrieveService,
            Mockito.mock(TopicRetrieveService.class),
            Mockito.mock(ProjectAccessValidator.class),
            Mockito.mock(MilestoneValidator.class),
            Mockito.mock(TaskReminderOperationService.class),
            Mockito.mock(ReminderConverter.class),
            Mockito.mock(TaskCustomFieldRetrieveService.class),
            Mockito.mock(TaskCustomFieldValueValidator.class),
            Mockito.mock(TaskCustomFieldVoConverter.class),
            Mockito.mock(TaskTeamVisibilityMaskService.class),
            Mockito.mock(TaskAccessValidator.class));

    @BeforeEach
    void setUp() {
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CREATOR_ID);
        Mockito.when(teamRetrieveService.checkTeamExistenceWithState("ws-1", "team-1", TeamStateType.ACTIVE)).thenReturn(true);
        Mockito.when(taskInitializeVoConverter.map(any(TaskInitializeRequest.class))).thenReturn(new TaskInitializeVo());
    }

    private TaskInitializeRequest taskAssignedToAssigneeRequest() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId("ws-1");
        request.setTeamId("team-1");
        request.setTitle("Task");
        request.setAssignedTo(ASSIGNEE_ID);
        return request;
    }

    @Test
    void anAssigneeWhoIsNotATeamMemberIsRefusedBeforeAnythingIsWritten() {
        Mockito.doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamMember(ASSIGNEE_ID, "team-1");

        assertThatThrownBy(() -> manager.initializeTask(taskAssignedToAssigneeRequest())).isInstanceOf(NoAccessException.class);
        Mockito.verifyNoInteractions(taskInitializeService);
    }

    @Test
    void anAssigneeMustBeAWorkspaceMemberAndATeamMember() {
        Mockito.when(taskInitializeService.initializeTaskAndReturnTaskId(any(TaskInitializeVo.class))).thenReturn("task-1");
        Mockito.when(taskRetrieveService.retrieve("task-1")).thenReturn(new TaskDto());

        manager.initializeTask(taskAssignedToAssigneeRequest());

        Mockito.verify(workspaceValidator).validateHasAccess(ASSIGNEE_ID, "ws-1");
        Mockito.verify(teamAccessValidator).validateTeamMember(ASSIGNEE_ID, "team-1");
        Mockito.verify(teamAccessValidator, Mockito.never()).validateTeamAccess(ASSIGNEE_ID, "team-1");
    }
}
