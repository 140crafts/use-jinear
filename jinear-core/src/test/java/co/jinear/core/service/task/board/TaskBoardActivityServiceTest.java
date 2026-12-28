package co.jinear.core.service.task.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TaskBoardActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_BOARD_ID = "board-1";
    private static final ZonedDateTime OLD_DUE_DATE = ZonedDateTime.parse("2026-12-08T09:30:00+03:00");
    private static final ZonedDateTime NEW_DUE_DATE = ZonedDateTime.parse("2026-12-11T18:00:00Z");
    private static final ZonedDateTime OLD_DUE_DATE_IN_UTC = ZonedDateTime.parse("2026-12-08T06:30:00Z");

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private TaskBoardActivityService taskBoardActivityService;

    @BeforeEach
    void setUp() {
        taskBoardActivityService = new TaskBoardActivityService(workspaceActivityService);
    }

    @Test
    void should_create_task_board_initialized_activity_with_title_as_new_state() {
        TaskBoardDto taskBoardDto = buildTaskBoard();
        taskBoardDto.setTitle("Sprint One");

        taskBoardActivityService.initializeTaskBoardInitializedActivity(PERFORMED_BY, SESSION_ID, taskBoardDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskBoardActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_BOARD_INITIALIZED, null, "Sprint One");
    }

    @Test
    void should_create_task_board_title_changed_activity_with_old_and_new_title() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setTitle("Sprint One");
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setTitle("Sprint Two");

        taskBoardActivityService.initializeTaskBoardTitleChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskBoardActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_BOARD_TITLE_CHANGED, "Sprint One", "Sprint Two");
    }

    @Test
    void should_not_create_task_board_title_changed_activity_when_title_is_the_same() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setTitle("Sprint One");
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setTitle("Sprint One");

        taskBoardActivityService.initializeTaskBoardTitleChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_task_board_due_date_changed_activity_with_old_and_new_due_date_in_utc() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setDueDate(OLD_DUE_DATE);
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setDueDate(NEW_DUE_DATE);

        taskBoardActivityService.initializeTaskBoardDueDateChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskBoardActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_BOARD_DUE_DATE_CHANGED, "2026-12-08T06:30:00Z", "2026-12-11T18:00:00Z");
    }

    @Test
    void should_create_task_board_due_date_changed_activity_without_new_state_when_due_date_is_cleared() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setDueDate(OLD_DUE_DATE);
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();

        taskBoardActivityService.initializeTaskBoardDueDateChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskBoardActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_BOARD_DUE_DATE_CHANGED, "2026-12-08T06:30:00Z", null);
    }

    @Test
    void should_not_create_task_board_due_date_changed_activity_when_due_date_is_the_same_instant_in_another_zone() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setDueDate(OLD_DUE_DATE);
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setDueDate(OLD_DUE_DATE_IN_UTC);

        taskBoardActivityService.initializeTaskBoardDueDateChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_task_board_state_changed_activity_with_old_and_new_state_names() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setState(TaskBoardStateType.OPEN);
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setState(TaskBoardStateType.CLOSED);

        taskBoardActivityService.initializeTaskBoardStateChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskBoardActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_BOARD_STATE_CHANGED, "OPEN", "CLOSED");
    }

    @Test
    void should_not_create_task_board_state_changed_activity_when_state_is_the_same() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setState(TaskBoardStateType.CLOSED);
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setState(TaskBoardStateType.CLOSED);

        taskBoardActivityService.initializeTaskBoardStateChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_task_board_color_changed_activity_with_old_and_new_color() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setColor("1C7ED6");
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setColor("37B24D");

        taskBoardActivityService.initializeTaskBoardColorChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskBoardActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_BOARD_COLOR_CHANGED, "1C7ED6", "37B24D");
    }

    @Test
    void should_not_create_task_board_color_changed_activity_when_color_is_the_same() {
        TaskBoardDto taskBoardDtoBeforeUpdate = buildTaskBoard();
        taskBoardDtoBeforeUpdate.setColor("1C7ED6");
        TaskBoardDto taskBoardDtoAfterUpdate = buildTaskBoard();
        taskBoardDtoAfterUpdate.setColor("1C7ED6");

        taskBoardActivityService.initializeTaskBoardColorChangedActivity(PERFORMED_BY, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertTaskBoardActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getBoardId()).isEqualTo(TASK_BOARD_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(TASK_BOARD_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
    }

    private TaskBoardDto buildTaskBoard() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setTaskBoardId(TASK_BOARD_ID);
        taskBoardDto.setWorkspaceId(WORKSPACE_ID);
        taskBoardDto.setProjectId(PROJECT_ID);
        return taskBoardDto;
    }
}
