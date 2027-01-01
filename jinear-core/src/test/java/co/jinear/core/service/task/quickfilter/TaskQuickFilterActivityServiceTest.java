package co.jinear.core.service.task.quickfilter;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TaskQuickFilterActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;

    private TaskQuickFilterActivityService taskQuickFilterActivityService;

    @BeforeEach
    void setUp() {
        taskQuickFilterActivityService = new TaskQuickFilterActivityService(workspaceActivityService);
    }

    @Test
    void should_write_initialized_activity_with_name() {
        taskQuickFilterActivityService.initializeTaskQuickFilterInitializedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Urgent"));

        assertActivity(WorkspaceActivityType.TASK_QUICK_FILTER_INITIALIZED, null, "Urgent");
    }

    @Test
    void should_write_name_changed_activity_with_both_names() {
        taskQuickFilterActivityService.initializeTaskQuickFilterNameChangedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Active"), quickFilter("In progress"));

        assertActivity(WorkspaceActivityType.TASK_QUICK_FILTER_NAME_CHANGED, "Active", "In progress");
    }

    @Test
    void should_not_write_name_changed_activity_when_name_is_the_same() {
        taskQuickFilterActivityService.initializeTaskQuickFilterNameChangedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Urgent"), quickFilter("Urgent"));

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_write_criteria_changed_activity() {
        taskQuickFilterActivityService.initializeTaskQuickFilterCriteriaChangedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Urgent"));

        assertActivity(WorkspaceActivityType.TASK_QUICK_FILTER_CRITERIA_CHANGED, null, null);
    }

    @Test
    void should_write_is_hidden_changed_activity_with_both_states() {
        TaskQuickFilterDto hidden = quickFilter("Urgent");
        hidden.setIsHidden(true);

        taskQuickFilterActivityService.initializeTaskQuickFilterIsHiddenChangedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Urgent"), hidden);

        assertActivity(WorkspaceActivityType.TASK_QUICK_FILTER_IS_HIDDEN_CHANGED, "false", "true");
    }

    @Test
    void should_not_write_is_hidden_changed_activity_when_state_is_the_same() {
        taskQuickFilterActivityService.initializeTaskQuickFilterIsHiddenChangedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Urgent"), quickFilter("Urgent"));

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_write_order_changed_activity_with_both_orders() {
        taskQuickFilterActivityService.initializeTaskQuickFilterOrderChangedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Urgent"), 0);

        assertActivity(WorkspaceActivityType.TASK_QUICK_FILTER_ORDER_CHANGED, "4", "0");
    }

    @Test
    void should_write_removed_activity_with_name() {
        taskQuickFilterActivityService.initializeTaskQuickFilterRemovedActivity(PERFORMED_BY, SESSION_ID, quickFilter("Urgent"));

        assertActivity(WorkspaceActivityType.TASK_QUICK_FILTER_REMOVED, "Urgent", null);
    }

    private TaskQuickFilterDto quickFilter(String name) {
        TaskQuickFilterDto taskQuickFilterDto = new TaskQuickFilterDto();
        taskQuickFilterDto.setTaskQuickFilterId("quick-filter-1");
        taskQuickFilterDto.setWorkspaceId("workspace-1");
        taskQuickFilterDto.setProjectId("project-1");
        taskQuickFilterDto.setName(name);
        taskQuickFilterDto.setIsHidden(false);
        taskQuickFilterDto.setOrder(4);
        return taskQuickFilterDto;
    }

    private void assertActivity(WorkspaceActivityType type, String oldState, String newState) {
        ArgumentCaptor<WorkspaceActivityCreateVo> activityCaptor = ArgumentCaptor.forClass(WorkspaceActivityCreateVo.class);
        verify(workspaceActivityService).createWorkspaceActivity(activityCaptor.capture());
        WorkspaceActivityCreateVo activity = activityCaptor.getValue();
        assertThat(activity.getType()).isEqualTo(type);
        assertThat(activity.getOldState()).isEqualTo(oldState);
        assertThat(activity.getNewState()).isEqualTo(newState);
        assertThat(activity.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(activity.getProjectId()).isEqualTo("project-1");
        assertThat(activity.getRelatedObjectId()).isEqualTo("quick-filter-1");
        assertThat(activity.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(activity.getPerformedBySessionId()).isEqualTo(SESSION_ID);
    }
}
