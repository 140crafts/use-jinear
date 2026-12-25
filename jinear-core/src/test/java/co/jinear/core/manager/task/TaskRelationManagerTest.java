package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskRelationInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.request.task.TaskRelationInitializeRequest;
import co.jinear.core.model.response.task.TaskRelationResponse;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.relation.TaskRelationInitializeService;
import co.jinear.core.service.task.relation.TaskRelationRemovalService;
import co.jinear.core.service.task.relation.TaskRelationRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskRelationManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String RELATED_TASK_ID = "task-2";
    private static final String RELATION_ID = "relation-1";

    @Mock
    private TaskRelationInitializeService taskRelationInitializeService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskRelationInitializeVoConverter taskRelationInitializeVoConverter;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskRelationRetrieveService taskRelationRetrieveService;
    @Mock
    private TaskRelationRemovalService taskRelationRemovalService;

    private TaskRelationManager taskRelationManager;

    @BeforeEach
    void setUp() {
        taskRelationManager = new TaskRelationManager(
                taskRelationInitializeService,
                taskAccessValidator,
                sessionInfoService,
                taskRelationInitializeVoConverter,
                taskRetrieveService,
                taskRelationRetrieveService,
                taskRelationRemovalService
        );
    }

    @Test
    void should_initialize_relation_between_two_tasks_the_account_can_see() {
        TaskRelationInitializeRequest request = buildRequest(TASK_ID, RELATED_TASK_ID);
        TaskDto taskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        TaskDto relatedTaskDto = buildTaskDto(RELATED_TASK_ID, PROJECT_ID);
        TaskRelationInitializeVo taskRelationInitializeVo = new TaskRelationInitializeVo();
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskRetrieveService.retrievePlain(RELATED_TASK_ID)).thenReturn(relatedTaskDto);
        when(taskRelationInitializeVoConverter.map(request, ACCOUNT_ID, SESSION_ID, taskDto)).thenReturn(taskRelationInitializeVo);
        when(taskRelationInitializeService.initializeTaskRelation(taskRelationInitializeVo)).thenReturn(taskRelationDto);

        TaskRelationResponse response = taskRelationManager.initializeTaskRelation(request);

        assertThat(response.getTaskRelationDto()).isSameAs(taskRelationDto);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, taskRelationInitializeVoConverter, taskRelationInitializeService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(taskRetrieveService).retrievePlain(RELATED_TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, relatedTaskDto);
        inOrder.verify(taskRelationInitializeVoConverter).map(request, ACCOUNT_ID, SESSION_ID, taskDto);
        inOrder.verify(taskRelationInitializeService).initializeTaskRelation(taskRelationInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_relation_of_task_to_itself() {
        TaskRelationInitializeRequest request = buildRequest(TASK_ID, TASK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskRelationManager.initializeTaskRelation(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.init-relation.cannot-relate-self");

        verifyNoInteractions(taskRetrieveService, taskAccessValidator, taskRelationInitializeService);
    }

    @Test
    void should_refuse_relation_before_related_task_is_read_when_task_is_hidden_from_account() {
        TaskRelationInitializeRequest request = buildRequest(TASK_ID, RELATED_TASK_ID);
        TaskDto taskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskRelationManager.initializeTaskRelation(request))
                .isInstanceOf(NoAccessException.class);

        verify(taskRetrieveService, never()).retrievePlain(RELATED_TASK_ID);
        verifyNoInteractions(taskRelationInitializeVoConverter, taskRelationInitializeService);
    }

    @Test
    void should_refuse_relation_when_related_task_is_hidden_from_account() {
        TaskRelationInitializeRequest request = buildRequest(TASK_ID, RELATED_TASK_ID);
        TaskDto taskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        TaskDto relatedTaskDto = buildTaskDto(RELATED_TASK_ID, PROJECT_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskRetrieveService.retrievePlain(RELATED_TASK_ID)).thenReturn(relatedTaskDto);
        doNothing().when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, relatedTaskDto);

        assertThatThrownBy(() -> taskRelationManager.initializeTaskRelation(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskRelationInitializeVoConverter, taskRelationInitializeService);
    }

    @Test
    void should_refuse_relation_between_tasks_of_different_projects() {
        TaskRelationInitializeRequest request = buildRequest(TASK_ID, RELATED_TASK_ID);
        TaskDto taskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        TaskDto relatedTaskDto = buildTaskDto(RELATED_TASK_ID, "project-2");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskRetrieveService.retrievePlain(RELATED_TASK_ID)).thenReturn(relatedTaskDto);

        assertThatThrownBy(() -> taskRelationManager.initializeTaskRelation(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskRelationInitializeVoConverter, taskRelationInitializeService);
    }

    @Test
    void should_refuse_relation_between_tasks_of_different_workspaces() {
        TaskRelationInitializeRequest request = buildRequest(TASK_ID, RELATED_TASK_ID);
        TaskDto taskDto = buildTaskDto(TASK_ID, PROJECT_ID);
        TaskDto relatedTaskDto = buildTaskDto(RELATED_TASK_ID, PROJECT_ID);
        relatedTaskDto.setWorkspaceId("workspace-2");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskRetrieveService.retrievePlain(RELATED_TASK_ID)).thenReturn(relatedTaskDto);

        assertThatThrownBy(() -> taskRelationManager.initializeTaskRelation(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskRelationInitializeVoConverter, taskRelationInitializeService);
    }

    @Test
    void should_delete_relation_after_access_to_its_task_is_validated() {
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        taskRelationDto.setTaskRelationId(RELATION_ID);
        taskRelationDto.setTaskId(TASK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskRelationRetrieveService.retrieveTaskRelation(RELATION_ID)).thenReturn(taskRelationDto);

        taskRelationManager.deleteTaskRelation(RELATION_ID);

        InOrder inOrder = inOrder(sessionInfoService, taskRelationRetrieveService, taskAccessValidator, taskRelationRemovalService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(taskRelationRetrieveService).retrieveTaskRelation(RELATION_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskRelationRemovalService).removeTaskRelation(RELATION_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_relation_deletion_when_task_is_hidden_from_account() {
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        taskRelationDto.setTaskRelationId(RELATION_ID);
        taskRelationDto.setTaskId(TASK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRelationRetrieveService.retrieveTaskRelation(RELATION_ID)).thenReturn(taskRelationDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> taskRelationManager.deleteTaskRelation(RELATION_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskRelationRemovalService);
    }

    @Test
    void should_refuse_relation_deletion_when_relation_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRelationRetrieveService.retrieveTaskRelation(RELATION_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskRelationManager.deleteTaskRelation(RELATION_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(taskAccessValidator, taskRelationRemovalService);
    }

    private TaskRelationInitializeRequest buildRequest(String taskId, String relatedTaskId) {
        TaskRelationInitializeRequest request = new TaskRelationInitializeRequest();
        request.setTaskId(taskId);
        request.setRelatedTaskId(relatedTaskId);
        request.setRelation(TaskRelationType.SUBTASK);
        return request;
    }

    private TaskDto buildTaskDto(String taskId, String projectId) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(taskId);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setProjectId(projectId);
        return taskDto;
    }
}
