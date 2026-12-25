package co.jinear.core.service.workspace.activity;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.repository.WorkspaceActivityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

class WorkspaceActivityServiceTest extends BaseTest {

    @Mock
    private WorkspaceActivityRepository workspaceActivityRepository;

    private WorkspaceActivityService workspaceActivityService;

    @BeforeEach
    void setUp() {
        workspaceActivityService = new WorkspaceActivityService(workspaceActivityRepository);
    }

    @Test
    void should_save_activity_with_every_field_of_create_vo() {
        WorkspaceActivityCreateVo workspaceActivityCreateVo = WorkspaceActivityCreateVo.builder()
                .workspaceId("workspace-1")
                .projectId("project-1")
                .taskId("task-1")
                .boardId("board-1")
                .notebookId("notebook-1")
                .noteId("note-1")
                .materialId("material-1")
                .type(WorkspaceActivityType.TASK_UPDATE_TOPIC)
                .performedBy("account-1")
                .performedBySessionId("session-1")
                .relatedObjectId("related-1")
                .oldState("topic-old")
                .newState("topic-new")
                .build();

        workspaceActivityService.createWorkspaceActivity(workspaceActivityCreateVo);

        ArgumentCaptor<WorkspaceActivity> activityCaptor = ArgumentCaptor.forClass(WorkspaceActivity.class);
        verify(workspaceActivityRepository).save(activityCaptor.capture());
        WorkspaceActivity workspaceActivity = activityCaptor.getValue();
        assertThat(workspaceActivity.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(workspaceActivity.getProjectId()).isEqualTo("project-1");
        assertThat(workspaceActivity.getTaskId()).isEqualTo("task-1");
        assertThat(workspaceActivity.getBoardId()).isEqualTo("board-1");
        assertThat(workspaceActivity.getNotebookId()).isEqualTo("notebook-1");
        assertThat(workspaceActivity.getNoteId()).isEqualTo("note-1");
        assertThat(workspaceActivity.getMaterialId()).isEqualTo("material-1");
        assertThat(workspaceActivity.getType()).isEqualTo(WorkspaceActivityType.TASK_UPDATE_TOPIC);
        assertThat(workspaceActivity.getPerformedBy()).isEqualTo("account-1");
        assertThat(workspaceActivity.getPerformedBySessionId()).isEqualTo("session-1");
        assertThat(workspaceActivity.getRelatedObjectId()).isEqualTo("related-1");
        assertThat(workspaceActivity.getOldState()).isEqualTo("topic-old");
        assertThat(workspaceActivity.getNewState()).isEqualTo("topic-new");
        assertThat(workspaceActivity.getWorkspaceActivityId()).isNull();
    }
}
