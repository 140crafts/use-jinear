package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.reminder.TaskReminderManager;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskReminderScheduleDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpTaskReminderView;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.reminder.job.ReminderJobRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.task.reminder.TaskReminderRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Map;

import static co.jinear.core.manager.mcp.tool.task.McpTaskReminderFixtures.START_DATE;
import static co.jinear.core.manager.mcp.tool.task.McpTaskReminderFixtures.TASK_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListTaskRemindersToolTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskReminderManager taskReminderManager;

    @Mock
    private ReminderConverter reminderConverter;

    @Mock
    private SessionInfoService sessionInfoService;

    @Mock
    private TaskAccessValidator taskAccessValidator;

    @Mock
    private TaskReminderOperationService taskReminderOperationService;

    @Mock
    private TaskReminderRetrieveService taskReminderRetrieveService;

    @Mock
    private ReminderJobRetrieveService reminderJobRetrieveService;

    @Mock
    private TaskRetrieveService taskRetrieveService;

    @Mock
    private TaskActivityService taskActivityService;

    private ListTaskRemindersTool listTaskRemindersTool;

    private ListTaskRemindersTool listTaskRemindersToolOverRealManager;

    @BeforeEach
    void setUp() {
        McpViewConverter mcpViewConverter = new McpViewConverter();
        listTaskRemindersTool = new ListTaskRemindersTool(taskReminderManager, mcpViewConverter);
        TaskReminderManager realTaskReminderManager = new TaskReminderManager(reminderConverter, sessionInfoService,
                taskAccessValidator, taskReminderOperationService, taskReminderRetrieveService, reminderJobRetrieveService,
                taskRetrieveService, taskActivityService);
        listTaskRemindersToolOverRealManager = new ListTaskRemindersTool(realTaskReminderManager, mcpViewConverter);
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = listTaskRemindersTool.definition();

        assertThat(definition.getName()).isEqualTo("list_task_reminders");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_map_every_reminder_with_its_next_instant() {
        List<TaskReminderScheduleDto> schedules = McpTaskReminderFixtures.schedules();
        when(taskReminderManager.retrieveTaskReminderSchedules(TASK_ID)).thenReturn(schedules);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        McpToolResult result = listTaskRemindersTool.call(context, arguments);

        List<McpTaskReminderView> items = items(result);
        assertThat(result.isError()).isFalse();
        assertThat(items).extracting(McpTaskReminderView::getTaskReminderId).containsExactly("tr-start", "tr-weekly", "tr-due");
        assertThat(items).extracting(McpTaskReminderView::getType).containsExactly("START_DATE", "SPECIFIC_DATE", "DUE_DATE");
        McpTaskReminderView weekly = items.get(1);
        assertThat(weekly.getTaskId()).isEqualTo(TASK_ID);
        assertThat(weekly.getRepeat()).isEqualTo("WEEKLY");
        assertThat(weekly.getRepeatUntil()).isEqualTo("2099-03-01T09:00:00Z");
        assertThat(weekly.getNextRemindAt()).isEqualTo("2099-01-12T06:00:00Z");
        assertThat(weekly.getCreatedByAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(items.get(0).getRepeatUntil()).isNull();
        assertThat(items.get(2).getNextRemindAt()).isNull();
    }

    @Test
    void should_read_the_next_pending_dates_of_all_reminders_in_one_call() {
        TaskReminderDto start = McpTaskReminderFixtures.taskReminder("tr-start", "r-start", TaskReminderType.ASSIGNED_DATE, RepeatType.NONE, null);
        TaskReminderDto fired = McpTaskReminderFixtures.taskReminder("tr-fired", "r-fired", TaskReminderType.SPECIFIC_DATE, RepeatType.NONE, null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskReminderRetrieveService.retrieveAllWithRelatedTask(TASK_ID)).thenReturn(List.of(start, fired));
        when(reminderJobRetrieveService.retrieveEarliestDates(List.of("r-start", "r-fired"), ReminderJobStatus.PENDING))
                .thenReturn(Map.of("r-start", START_DATE));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        McpToolResult result = listTaskRemindersToolOverRealManager.call(context, arguments);

        verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        List<McpTaskReminderView> items = items(result);
        assertThat(items).extracting(McpTaskReminderView::getTaskReminderId).containsExactly("tr-start", "tr-fired");
        assertThat(items).extracting(McpTaskReminderView::getNextRemindAt).containsExactly("2099-01-05T09:00:00Z", null);
    }

    @Test
    void should_read_nothing_without_task_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1"}
                """);

        assertThatThrownBy(() -> listTaskRemindersToolOverRealManager.call(context, arguments))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskReminderRetrieveService, reminderJobRetrieveService);
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listTaskRemindersTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskId");
                });

        verifyNoInteractions(taskReminderManager);
    }

    @SuppressWarnings("unchecked")
    private List<McpTaskReminderView> items(McpToolResult result) {
        return ((McpListView<McpTaskReminderView>) result.getStructuredContent()).getItems();
    }
}
