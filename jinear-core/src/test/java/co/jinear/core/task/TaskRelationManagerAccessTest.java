package co.jinear.core.task;

import co.jinear.core.converter.task.TaskRelationInitializeVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.task.TaskRelationManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.request.task.TaskRelationInitializeRequest;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.relation.TaskRelationInitializeService;
import co.jinear.core.service.task.relation.TaskRelationRemovalService;
import co.jinear.core.service.task.relation.TaskRelationRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskRelationManagerAccessTest {

    private static final String CALLER = "caller";

    private final TaskRelationInitializeService taskRelationInitializeService = Mockito.mock(TaskRelationInitializeService.class);
    private final TaskAccessValidator taskAccessValidator = Mockito.mock(TaskAccessValidator.class);
    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskRelationInitializeVoConverter taskRelationInitializeVoConverter = Mockito.mock(TaskRelationInitializeVoConverter.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TaskRelationManager taskRelationManager = new TaskRelationManager(
            taskRelationInitializeService,
            taskAccessValidator,
            sessionInfoService,
            taskRelationInitializeVoConverter,
            taskRetrieveService,
            Mockito.mock(TaskRelationRetrieveService.class),
            Mockito.mock(TaskRelationRemovalService.class));

    private final TaskDto taskOfCaller = taskInTheSameTeam("task-of-caller");
    private final TaskDto relatedTask = taskInTheSameTeam("related-task");

    private TaskDto taskInTheSameTeam(String taskId) {
        TaskDto task = new TaskDto();
        task.setTaskId(taskId);
        task.setWorkspaceId("ws-1");
        task.setTeamId("team-1");
        return task;
    }

    private TaskRelationInitializeRequest relationRequest() {
        TaskRelationInitializeRequest request = new TaskRelationInitializeRequest();
        request.setTaskId("task-of-caller");
        request.setRelatedTaskId("related-task");
        request.setRelation(TaskRelationType.SUBTASK);
        return request;
    }

    @BeforeEach
    void setUp() {
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
        Mockito.when(taskRetrieveService.retrievePlain("task-of-caller")).thenReturn(taskOfCaller);
        Mockito.when(taskRetrieveService.retrievePlain("related-task")).thenReturn(relatedTask);
    }

    @Test
    void aRelationToATaskTheCallerCannotSeeIsRefused() {
        Mockito.doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(CALLER, relatedTask);

        assertThatThrownBy(() -> taskRelationManager.initializeTaskRelation(relationRequest())).isInstanceOf(NoAccessException.class);
        Mockito.verifyNoInteractions(taskRelationInitializeService);
    }

    @Test
    void aRelationFromATaskTheCallerCannotSeeIsRefusedBeforeTheRelatedTaskIsRead() {
        Mockito.doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(CALLER, taskOfCaller);

        assertThatThrownBy(() -> taskRelationManager.initializeTaskRelation(relationRequest())).isInstanceOf(NoAccessException.class);
        Mockito.verify(taskRetrieveService, Mockito.never()).retrievePlain("related-task");
        Mockito.verifyNoInteractions(taskRelationInitializeService);
    }

    @Test
    void aRelationBetweenTwoTasksTheCallerCanSeeIsCreated() {
        TaskRelationInitializeVo taskRelationInitializeVo = new TaskRelationInitializeVo();
        Mockito.when(taskRelationInitializeVoConverter.map(Mockito.any(TaskRelationInitializeRequest.class), Mockito.eq(CALLER), Mockito.eq(taskOfCaller))).thenReturn(taskRelationInitializeVo);

        taskRelationManager.initializeTaskRelation(relationRequest());

        Mockito.verify(taskAccessValidator).validateTaskAccess(CALLER, taskOfCaller);
        Mockito.verify(taskAccessValidator).validateTaskAccess(CALLER, relatedTask);
        Mockito.verify(taskRelationInitializeService).initializeTaskRelation(taskRelationInitializeVo);
    }
}
