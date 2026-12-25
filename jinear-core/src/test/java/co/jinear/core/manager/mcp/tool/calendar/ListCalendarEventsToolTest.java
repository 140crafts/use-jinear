package co.jinear.core.manager.mcp.tool.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.calendar.CalendarEventManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.calendar.CalendarEventSourceType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpCalendarEventView;
import co.jinear.core.model.mcp.view.McpListView;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.response.calendar.CalendarEventListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListCalendarEventsToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private CalendarEventManager calendarEventManager;

    private ListCalendarEventsTool listCalendarEventsTool;

    @BeforeEach
    void setUp() {
        listCalendarEventsTool = new ListCalendarEventsTool(calendarEventManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_calendar_read_scope() {
        McpToolDefinition definition = listCalendarEventsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_calendar_events");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.CALENDAR_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_events_of_the_window_with_the_given_filters() {
        TaskDto relatedTask = new TaskDto();
        relatedTask.setTaskId("task-1");
        CalendarEventDto calendarEventDto = new CalendarEventDto();
        calendarEventDto.setCalendarEventId("event-1");
        calendarEventDto.setWorkspaceId(WORKSPACE_ID);
        calendarEventDto.setTitle("Release");
        calendarEventDto.setAssignedDate(ZonedDateTime.parse("2026-12-10T09:00:00Z"));
        calendarEventDto.setDueDate(ZonedDateTime.parse("2026-12-10T10:00:00Z"));
        calendarEventDto.setCalendarEventSourceType(CalendarEventSourceType.TASK);
        calendarEventDto.setRelatedTask(relatedTask);
        CalendarEventListingResponse response = new CalendarEventListingResponse();
        response.setCalendarEventDtoList(List.of(calendarEventDto));
        when(calendarEventManager.filterCalendarEvents(any(CalendarEventFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","from":"2026-12-07","to":"2026-12-14T00:00:00Z",
                 "projectIds":["project-1"],"calendarIds":[],"collaboratorIds":["account-2"]}
                """);

        McpToolResult result = listCalendarEventsTool.call(context, arguments);

        ArgumentCaptor<CalendarEventFilterRequest> requestCaptor = ArgumentCaptor.forClass(CalendarEventFilterRequest.class);
        verify(calendarEventManager).filterCalendarEvents(requestCaptor.capture());
        CalendarEventFilterRequest request = requestCaptor.getValue();
        assertThat(request.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(request.getTimespanStart().toInstant()).isEqualTo(Instant.parse("2026-12-07T00:00:00Z"));
        assertThat(request.getTimespanEnd().toInstant()).isEqualTo(Instant.parse("2026-12-14T00:00:00Z"));
        assertThat(request.getProjectIdList()).containsExactly("project-1");
        assertThat(request.getCalendarIdList()).isNull();
        assertThat(request.getCollaboratorIds()).containsExactly("account-2");
        McpListView<McpCalendarEventView> view = (McpListView<McpCalendarEventView>) result.getStructuredContent();
        assertThat(view.getCount()).isEqualTo(1);
        McpCalendarEventView event = view.getItems().getFirst();
        assertThat(event.getCalendarEventId()).isEqualTo("event-1");
        assertThat(event.getStartsAt()).isEqualTo("2026-12-10T09:00:00Z");
        assertThat(event.getEndsAt()).isEqualTo("2026-12-10T10:00:00Z");
        assertThat(event.getSourceType()).isEqualTo("TASK");
        assertThat(event.getRelatedTaskId()).isEqualTo("task-1");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_return_error_when_window_ends_before_it_starts() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","from":"2026-12-14","to":"2026-12-07"}
                """);

        McpToolResult result = listCalendarEventsTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.calendar.range");
        verifyNoInteractions(calendarEventManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_window_end_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","from":"2026-12-07"}
                """);

        assertThatThrownBy(() -> listCalendarEventsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("to");
                });

        verifyNoInteractions(calendarEventManager);
    }
}
