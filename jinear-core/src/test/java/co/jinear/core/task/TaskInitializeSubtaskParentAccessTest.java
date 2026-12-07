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

class TaskInitializeSubtaskParentAccessTest {

    private static final String CREATOR_ID = "creator";

    private final TaskInitializeService taskInitializeService = Mockito.mock(TaskInitializeService.class);
    private final TeamRetrieveService teamRetrieveService = Mockito.mock(TeamRetrieveService.class);
    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskInitializeVoConverter taskInitializeVoConverter = Mockito.mock(TaskInitializeVoConverter.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TaskAccessValidator taskAccessValidator = Mockito.mock(TaskAccessValidator.class);
    private final TaskInitializeManager manager = new TaskInitializeManager(
            taskInitializeService,
            teamRetrieveService,
            sessionInfoService,
            Mockito.mock(WorkspaceValidator.class),
            Mockito.mock(TeamAccessValidator.class),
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
            taskAccessValidator);

    private final TaskDto parentInTheSameTeam = new TaskDto();

    @BeforeEach
    void setUp() {
        parentInTheSameTeam.setTaskId("parent-1");
        parentInTheSameTeam.setWorkspaceId("ws-1");
        parentInTheSameTeam.setTeamId("team-1");
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CREATOR_ID);
        Mockito.when(teamRetrieveService.checkTeamExistenceWithState("ws-1", "team-1", TeamStateType.ACTIVE)).thenReturn(true);
        Mockito.when(taskInitializeVoConverter.map(any(TaskInitializeRequest.class))).thenReturn(new TaskInitializeVo());
        Mockito.when(taskRetrieveService.retrievePlain("parent-1")).thenReturn(parentInTheSameTeam);
    }

    private TaskInitializeRequest subtaskOfParentRequest() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId("ws-1");
        request.setTeamId("team-1");
        request.setTitle("Subtask");
        request.setSubTaskOf("parent-1");
        return request;
    }

    @Test
    void aSubtaskUnderAParentHiddenFromTheCreatorIsRefusedBeforeAnythingIsWritten() {
        Mockito.doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(CREATOR_ID, parentInTheSameTeam);

        assertThatThrownBy(() -> manager.initializeTask(subtaskOfParentRequest())).isInstanceOf(NoAccessException.class);
        Mockito.verifyNoInteractions(taskInitializeService);
    }

    @Test
    void aSubtaskUnderAParentTheCreatorCanSeeIsCreated() {
        Mockito.when(taskInitializeService.initializeTaskAndReturnTaskId(any(TaskInitializeVo.class))).thenReturn("task-1");
        Mockito.when(taskRetrieveService.retrieve("task-1")).thenReturn(new TaskDto());

        manager.initializeTask(subtaskOfParentRequest());

        Mockito.verify(taskAccessValidator).validateTaskAccess(CREATOR_ID, parentInTheSameTeam);
        Mockito.verify(taskInitializeService).initializeTaskAndReturnTaskId(any(TaskInitializeVo.class));
    }
}
