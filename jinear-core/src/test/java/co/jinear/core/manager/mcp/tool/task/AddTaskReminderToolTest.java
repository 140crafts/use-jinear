package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.reminder.TaskReminderManager;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskReminderScheduleDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.mcp.view.McpTaskReminderView;
import co.jinear.core.model.request.reminder.TaskReminderInitializeRequest;
import co.jinear.core.model.response.reminder.ReminderResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Stream;

import static co.jinear.core.manager.mcp.tool.task.McpTaskReminderFixtures.TASK_ID;
import static co.jinear.core.manager.mcp.tool.task.McpTaskReminderFixtures.WEEKLY_END;
import static co.jinear.core.manager.mcp.tool.task.McpTaskReminderFixtures.WEEKLY_NEXT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AddTaskReminderToolTest extends BaseTest {

    @Mock
    private TaskReminderManager taskReminderManager;

    private AddTaskReminderTool addTaskReminderTool;

    @BeforeEach
    void setUp() {
        addTaskReminderTool = new AddTaskReminderTool(taskReminderManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = addTaskReminderTool.definition();

        assertThat(definition.getName()).isEqualTo("add_task_reminder");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_send_every_requested_reminder_and_return_only_the_created_ones() {
        ReminderResponse response = McpTaskReminderFixtures.created("r-start", "r-weekly");
        List<TaskReminderScheduleDto> schedules = McpTaskReminderFixtures.schedules();
        when(taskReminderManager.initializeTaskReminder(any(TaskReminderInitializeRequest.class))).thenReturn(response);
        when(taskReminderManager.retrieveTaskReminderSchedules(TASK_ID)).thenReturn(schedules);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","atStartDate":true,"remindAt":"2099-01-05T09:00:00+03:00",
                 "repeat":"WEEKLY","repeatUntil":"2099-03-01T09:00:00Z"}
                """);

        McpToolResult result = addTaskReminderTool.call(context, arguments);

        TaskReminderInitializeRequest request = sentRequest();
        assertThat(request.getTaskId()).isEqualTo(TASK_ID);
        assertThat(request.getBeforeAssignedDate()).isTrue();
        assertThat(request.getBeforeDueDate()).isFalse();
        assertThat(request.getSpecificRemindDate()).isEqualTo(ZonedDateTime.parse("2099-01-05T09:00:00+03:00"));
        assertThat(request.getSpecificRemindDateRepeatType()).isEqualTo(RepeatType.WEEKLY);
        assertThat(request.getSpecificRemindRepeatEnd()).isEqualTo(WEEKLY_END);
        assertThat(result.isError()).isFalse();
        assertThat(items(result)).extracting(McpTaskReminderView::getTaskReminderId).containsExactly("tr-start", "tr-weekly");
    }

    @Test
    void should_take_the_reminder_fields_from_the_created_reminders_when_the_re_read_lacks_them() {
        TaskReminderDto weekly = McpTaskReminderFixtures.taskReminder("tr-weekly", "r-weekly", TaskReminderType.SPECIFIC_DATE, RepeatType.WEEKLY, WEEKLY_END);
        ReminderDto createdReminder = weekly.getReminder();
        weekly.setReminder(null);
        ReminderResponse response = new ReminderResponse();
        response.setReminders(List.of(createdReminder));
        TaskReminderScheduleDto weeklySchedule = McpTaskReminderFixtures.schedule(weekly, WEEKLY_NEXT);
        when(taskReminderManager.initializeTaskReminder(any(TaskReminderInitializeRequest.class))).thenReturn(response);
        when(taskReminderManager.retrieveTaskReminderSchedules(TASK_ID)).thenReturn(List.of(weeklySchedule));
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","remindAt":"2099-01-05T09:00:00Z","repeat":"WEEKLY"}
                """);

        McpToolResult result = addTaskReminderTool.call(context, arguments);

        McpTaskReminderView view = items(result).getFirst();
        assertThat(view.getCreatedByAccountId()).isEqualTo("account-1");
        assertThat(view.getRepeat()).isEqualTo("WEEKLY");
        assertThat(view.getRepeatUntil()).isEqualTo("2099-03-01T09:00:00Z");
    }

    @Test
    void should_default_the_repeat_of_a_specific_reminder_to_none() {
        ReminderResponse response = McpTaskReminderFixtures.created("r-weekly");
        List<TaskReminderScheduleDto> schedules = McpTaskReminderFixtures.schedules();
        when(taskReminderManager.initializeTaskReminder(any(TaskReminderInitializeRequest.class))).thenReturn(response);
        when(taskReminderManager.retrieveTaskReminderSchedules(TASK_ID)).thenReturn(schedules);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","remindAt":"2099-01-05T09:00:00Z"}
                """);

        addTaskReminderTool.call(context, arguments);

        TaskReminderInitializeRequest request = sentRequest();
        assertThat(request.getSpecificRemindDateRepeatType()).isEqualTo(RepeatType.NONE);
        assertThat(request.getSpecificRemindRepeatEnd()).isNull();
        assertThat(request.getBeforeAssignedDate()).isFalse();
    }

    @Test
    void should_leave_the_specific_fields_empty_with_only_date_reminders() {
        ReminderResponse response = McpTaskReminderFixtures.created("r-due");
        List<TaskReminderScheduleDto> schedules = McpTaskReminderFixtures.schedules();
        when(taskReminderManager.initializeTaskReminder(any(TaskReminderInitializeRequest.class))).thenReturn(response);
        when(taskReminderManager.retrieveTaskReminderSchedules(TASK_ID)).thenReturn(schedules);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","atDueDate":true}
                """);

        McpToolResult result = addTaskReminderTool.call(context, arguments);

        TaskReminderInitializeRequest request = sentRequest();
        assertThat(request.getBeforeDueDate()).isTrue();
        assertThat(request.getSpecificRemindDate()).isNull();
        assertThat(request.getSpecificRemindDateRepeatType()).isNull();
        assertThat(items(result)).extracting(McpTaskReminderView::getType).containsExactly("DUE_DATE");
    }

    @ParameterizedTest
    @MethodSource("inconsistentRequests")
    void should_return_error_without_calling_the_manager_when_request_is_inconsistent(String json, String errorKey) {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments(json);

        McpToolResult result = addTaskReminderTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo(errorKey);
        verifyNoInteractions(taskReminderManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_remind_at_is_in_the_past() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","remindAt":"2001-01-05T09:00:00Z"}
                """);

        assertThatThrownBy(() -> addTaskReminderTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("remindAt");
                });

        verifyNoInteractions(taskReminderManager);
    }

    @Test
    void should_explain_why_nothing_was_created_when_the_manager_refuses() {
        when(taskReminderManager.initializeTaskReminder(any(TaskReminderInitializeRequest.class))).thenThrow(new BusinessException());
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskId":"task-1","atStartDate":true}
                """);

        McpToolResult result = addTaskReminderTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.reminder.not-added");
        verify(taskReminderManager, never()).retrieveTaskReminderSchedules(anyString());
    }

    static Stream<Arguments> inconsistentRequests() {
        return Stream.of(
                Arguments.of("{\"taskId\":\"task-1\"}", "mcp.error.reminder.nothing-to-add"),
                Arguments.of("{\"taskId\":\"task-1\",\"atStartDate\":false,\"atDueDate\":false}", "mcp.error.reminder.nothing-to-add"),
                Arguments.of("{\"taskId\":\"task-1\",\"atDueDate\":true,\"repeat\":\"DAILY\"}", "mcp.error.reminder.repeat-needs-remind-at"),
                Arguments.of("{\"taskId\":\"task-1\",\"atDueDate\":true,\"repeatUntil\":\"2099-03-01T09:00:00Z\"}",
                        "mcp.error.reminder.repeat-needs-remind-at"),
                Arguments.of("{\"taskId\":\"task-1\",\"remindAt\":\"2099-01-05T09:00:00Z\",\"repeatUntil\":\"2099-03-01T09:00:00Z\"}",
                        "mcp.error.reminder.repeat-until-needs-repeat"),
                Arguments.of("{\"taskId\":\"task-1\",\"remindAt\":\"2099-01-05T09:00:00Z\",\"repeat\":\"NONE\",\"repeatUntil\":\"2099-03-01T09:00:00Z\"}",
                        "mcp.error.reminder.repeat-until-needs-repeat"),
                Arguments.of("{\"taskId\":\"task-1\",\"remindAt\":\"2099-03-01T09:00:00Z\",\"repeat\":\"DAILY\",\"repeatUntil\":\"2099-01-05T09:00:00Z\"}",
                        "mcp.error.reminder.repeat-until-order"));
    }

    private TaskReminderInitializeRequest sentRequest() {
        ArgumentCaptor<TaskReminderInitializeRequest> requestCaptor = ArgumentCaptor.forClass(TaskReminderInitializeRequest.class);
        verify(taskReminderManager).initializeTaskReminder(requestCaptor.capture());
        return requestCaptor.getValue();
    }

    @SuppressWarnings("unchecked")
    private List<McpTaskReminderView> items(McpToolResult result) {
        return ((McpListView<McpTaskReminderView>) result.getStructuredContent()).getItems();
    }
}
