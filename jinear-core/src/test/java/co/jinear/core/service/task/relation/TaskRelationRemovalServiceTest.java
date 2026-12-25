package co.jinear.core.service.task.relation;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.repository.TaskRelationRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.TaskRetrieveService;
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

class TaskRelationRemovalServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String RELATED_TASK_ID = "task-2";
    private static final String RELATION_ID = "relation-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private TaskRelationRepository taskRelationRepository;
    @Mock
    private TaskRelationRetrieveService taskRelationRetrieveService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Mock
    private PassiveService passiveService;

    private TaskRelationRemovalService taskRelationRemovalService;

    @BeforeEach
    void setUp() {
        taskRelationRemovalService = new TaskRelationRemovalService(
                taskRelationRepository,
                taskRelationRetrieveService,
                taskRetrieveService,
                workspaceActivityService,
                passiveService
        );
    }

    @Test
    void should_passivize_relation_and_initialize_removal_activity_on_both_tasks() {
        TaskRelation taskRelation = new TaskRelation();
        taskRelation.setTaskRelationId(RELATION_ID);
        taskRelation.setTaskId(TASK_ID);
        taskRelation.setRelatedTaskId(RELATED_TASK_ID);
        TaskDto taskDto = new TaskDto();
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setProjectId(PROJECT_ID);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);
        when(taskRelationRetrieveService.retrieveTaskRelationEntity(RELATION_ID)).thenReturn(taskRelation);
        when(taskRelationRepository.save(taskRelation)).thenReturn(taskRelation);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);

        taskRelationRemovalService.removeTaskRelation(RELATION_ID, ACCOUNT_ID, SESSION_ID);

        assertThat(taskRelation.getPassiveId()).isEqualTo(PASSIVE_ID);
        ArgumentCaptor<WorkspaceActivityCreateVo> activityCaptor = ArgumentCaptor.forClass(WorkspaceActivityCreateVo.class);
        verify(workspaceActivityService, times(2)).createWorkspaceActivity(activityCaptor.capture());
        List<WorkspaceActivityCreateVo> activities = activityCaptor.getAllValues();
        assertThat(activities)
                .extracting(WorkspaceActivityCreateVo::getTaskId)
                .containsExactly(TASK_ID, RELATED_TASK_ID);
        assertThat(activities).allSatisfy(activity -> {
            assertThat(activity.getType()).isEqualTo(WorkspaceActivityType.RELATION_REMOVED);
            assertThat(activity.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
            assertThat(activity.getProjectId()).isEqualTo(PROJECT_ID);
            assertThat(activity.getPerformedBy()).isEqualTo(ACCOUNT_ID);
            assertThat(activity.getPerformedBySessionId()).isEqualTo(SESSION_ID);
            assertThat(activity.getRelatedObjectId()).isEqualTo(RELATION_ID);
        });
    }

    @Test
    void should_throw_exception_when_relation_does_not_exist() {
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);
        when(taskRelationRetrieveService.retrieveTaskRelationEntity(RELATION_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskRelationRemovalService.removeTaskRelation(RELATION_ID, ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(taskRelationRepository, workspaceActivityService);
    }
}
