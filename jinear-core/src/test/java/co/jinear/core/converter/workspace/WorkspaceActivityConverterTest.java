package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDtoConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceActivityConverterTest extends BaseTest {

    private static final String ACTIVITY_ID = "activity-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String PERFORMED_BY_ACCOUNT_ID = "account-performer";
    private static final String PERFORMED_BY_USERNAME = "performer";
    private static final String RELATED_ACCOUNT_ID = "account-related";
    private static final String RELATED_USERNAME = "related";
    private static final String OLD_STATE = "old";
    private static final String NEW_STATE = "new";
    private static final String BOARD_ID = "board-1";
    private static final String BOARD_TITLE = "Board";

    @Mock
    private TaskDtoConverter taskDtoConverter;

    private WorkspaceActivityConverter converter;

    @BeforeEach
    void setUp() {
        converter = new WorkspaceActivityConverterImpl(taskDtoConverter);
    }

    @Test
    void should_map() {
        Date createdDate = new Date();
        Account performedByAccount = buildAccount(PERFORMED_BY_ACCOUNT_ID, PERFORMED_BY_USERNAME);
        Account relatedAccount = buildAccount(RELATED_ACCOUNT_ID, RELATED_USERNAME);
        SessionInfo performedBySession = new SessionInfo();
        performedBySession.setClientName("Claude");
        Task relatedTask = new Task();
        TaskDto relatedTaskDto = new TaskDto();
        TaskBoard taskBoard = new TaskBoard();
        taskBoard.setTaskBoardId(BOARD_ID);
        taskBoard.setTitle(BOARD_TITLE);
        WorkspaceActivity workspaceActivity = new WorkspaceActivity();
        workspaceActivity.setWorkspaceActivityId(ACTIVITY_ID);
        workspaceActivity.setWorkspaceId(WORKSPACE_ID);
        workspaceActivity.setProjectId(PROJECT_ID);
        workspaceActivity.setTaskId(TASK_ID);
        workspaceActivity.setType(WorkspaceActivityType.TASK_UPDATE_TOPIC);
        workspaceActivity.setPerformedBy(PERFORMED_BY_ACCOUNT_ID);
        workspaceActivity.setRelatedObjectId(RELATED_ACCOUNT_ID);
        workspaceActivity.setOldState(OLD_STATE);
        workspaceActivity.setNewState(NEW_STATE);
        workspaceActivity.setCreatedDate(createdDate);
        workspaceActivity.setPerformedByAccount(performedByAccount);
        workspaceActivity.setPerformedBySession(performedBySession);
        workspaceActivity.setRelatedAccount(relatedAccount);
        workspaceActivity.setRelatedTask(relatedTask);
        workspaceActivity.setTaskBoard(taskBoard);
        when(taskDtoConverter.map(relatedTask)).thenReturn(relatedTaskDto);

        WorkspaceActivityDto result = converter.map(workspaceActivity);

        assertThat(result.getWorkspaceActivityId()).isEqualTo(ACTIVITY_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getTaskId()).isEqualTo(TASK_ID);
        assertThat(result.getType()).isEqualTo(WorkspaceActivityType.TASK_UPDATE_TOPIC);
        assertThat(result.getPerformedBy()).isEqualTo(PERFORMED_BY_ACCOUNT_ID);
        assertThat(result.getRelatedObjectId()).isEqualTo(RELATED_ACCOUNT_ID);
        assertThat(result.getOldState()).isEqualTo(OLD_STATE);
        assertThat(result.getNewState()).isEqualTo(NEW_STATE);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPerformedByAccount().getAccountId()).isEqualTo(PERFORMED_BY_ACCOUNT_ID);
        assertThat(result.getPerformedByAccount().getUsername()).isEqualTo(PERFORMED_BY_USERNAME);
        assertThat(result.getViaClientName()).isEqualTo("Claude");
        assertThat(result.getRelatedAccount().getAccountId()).isEqualTo(RELATED_ACCOUNT_ID);
        assertThat(result.getRelatedAccount().getUsername()).isEqualTo(RELATED_USERNAME);
        assertThat(result.getRelatedTask()).isSameAs(relatedTaskDto);
        assertThat(result.getTaskBoard().getTaskBoardId()).isEqualTo(BOARD_ID);
        assertThat(result.getTaskBoard().getTitle()).isEqualTo(BOARD_TITLE);
    }

    @Test
    void should_map_to_null_when_activity_is_null() {
        WorkspaceActivityDto result = converter.map(null);

        assertThat(result).isNull();
    }

    @Test
    void should_map_null_accounts_task_and_board_to_null() {
        WorkspaceActivity workspaceActivity = new WorkspaceActivity();
        workspaceActivity.setWorkspaceActivityId(ACTIVITY_ID);

        WorkspaceActivityDto result = converter.map(workspaceActivity);

        assertThat(result.getWorkspaceActivityId()).isEqualTo(ACTIVITY_ID);
        assertThat(result.getPerformedByAccount()).isNull();
        assertThat(result.getViaClientName()).isNull();
        assertThat(result.getRelatedAccount()).isNull();
        assertThat(result.getRelatedTask()).isNull();
        assertThat(result.getTaskBoard()).isNull();
    }

    private Account buildAccount(String accountId, String usernameValue) {
        Username username = new Username();
        username.setUsername(usernameValue);
        Account account = new Account();
        account.setAccountId(accountId);
        account.setUsername(username);
        return account;
    }
}
