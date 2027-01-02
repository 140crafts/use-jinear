package co.jinear.core.service.task.relation;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskRelationConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.repository.TaskRelationRepository;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskRelationInitializeServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String RELATED_TASK_ID = "task-2";
    private static final String RELATION_ID = "relation-1";

    @Mock
    private TaskRelationRepository taskRelationRepository;
    @Mock
    private TaskRelationRetrieveService taskRelationRetrieveService;
    @Mock
    private TaskRelationConverter taskRelationConverter;
    @Mock
    private WorkspaceActivityService workspaceActivityService;

    private TaskRelationInitializeService taskRelationInitializeService;

    @BeforeEach
    void setUp() {
        taskRelationInitializeService = new TaskRelationInitializeService(
                taskRelationRepository,
                taskRelationRetrieveService,
                taskRelationConverter,
                workspaceActivityService
        );
    }

    @Test
    void should_save_relation_and_initialize_activity_on_both_tasks() {
        TaskRelationInitializeVo taskRelationInitializeVo = buildInitializeVo();
        TaskRelation taskRelation = new TaskRelation();
        TaskRelation savedTaskRelation = new TaskRelation();
        savedTaskRelation.setTaskRelationId(RELATION_ID);
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        when(taskRelationRetrieveService.isRelationExists(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK)).thenReturn(false);
        when(taskRelationConverter.map(taskRelationInitializeVo)).thenReturn(taskRelation);
        when(taskRelationRepository.save(taskRelation)).thenAnswer(invocation -> {
            taskRelation.setTaskRelationId(RELATION_ID);
            return savedTaskRelation;
        });
        when(taskRelationConverter.map(savedTaskRelation)).thenReturn(taskRelationDto);

        TaskRelationDto result = taskRelationInitializeService.initializeTaskRelation(taskRelationInitializeVo);

        assertThat(result).isSameAs(taskRelationDto);
        ArgumentCaptor<WorkspaceActivityCreateVo> activityCaptor = ArgumentCaptor.forClass(WorkspaceActivityCreateVo.class);
        verify(workspaceActivityService, times(2)).createWorkspaceActivity(activityCaptor.capture());
        List<WorkspaceActivityCreateVo> activities = activityCaptor.getAllValues();
        assertThat(activities)
                .extracting(WorkspaceActivityCreateVo::getTaskId)
                .containsExactly(TASK_ID, RELATED_TASK_ID);
        assertThat(activities).allSatisfy(activity -> {
            assertThat(activity.getType()).isEqualTo(WorkspaceActivityType.RELATION_INITIALIZED);
            assertThat(activity.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
            assertThat(activity.getProjectId()).isEqualTo(PROJECT_ID);
            assertThat(activity.getPerformedBy()).isEqualTo(ACCOUNT_ID);
            assertThat(activity.getPerformedBySessionId()).isEqualTo(SESSION_ID);
            assertThat(activity.getRelatedObjectId()).isEqualTo(RELATION_ID);
        });
    }

    @Test
    void should_throw_exception_when_relation_already_exists() {
        TaskRelationInitializeVo taskRelationInitializeVo = buildInitializeVo();
        when(taskRelationRetrieveService.isRelationExists(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK)).thenReturn(true);

        assertThatThrownBy(() -> taskRelationInitializeService.initializeTaskRelation(taskRelationInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.init-relation.already-exists");

        verifyNoInteractions(taskRelationConverter, taskRelationRepository, workspaceActivityService);
    }

    @Test
    void should_throw_exception_when_relation_creates_circle() {
        TaskRelationInitializeVo taskRelationInitializeVo = buildInitializeVo();
        when(taskRelationRetrieveService.isTaskAncestorOfDescendantTask(TASK_ID, RELATED_TASK_ID, TaskRelationType.SUBTASK)).thenReturn(true);

        assertThatThrownBy(() -> taskRelationInitializeService.initializeTaskRelation(taskRelationInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.init-relation.creates-circle");

        verifyNoInteractions(taskRelationConverter, taskRelationRepository, workspaceActivityService);
    }

    private TaskRelationInitializeVo buildInitializeVo() {
        TaskRelationInitializeVo taskRelationInitializeVo = new TaskRelationInitializeVo();
        taskRelationInitializeVo.setTaskId(TASK_ID);
        taskRelationInitializeVo.setRelatedTaskId(RELATED_TASK_ID);
        taskRelationInitializeVo.setRelation(TaskRelationType.SUBTASK);
        taskRelationInitializeVo.setWorkspaceId(WORKSPACE_ID);
        taskRelationInitializeVo.setProjectId(PROJECT_ID);
        taskRelationInitializeVo.setPerformedBy(ACCOUNT_ID);
        taskRelationInitializeVo.setPerformedBySessionId(SESSION_ID);
        return taskRelationInitializeVo;
    }
}
