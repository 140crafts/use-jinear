package co.jinear.core.converter.calendar;

import biweekly.ICalendar;
import biweekly.component.VEvent;
import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.calendar.CalendarEventSourceType;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CalendarEventsToICalConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_TITLE = "Jinear IT";
    private static final String WORKSPACE_USERNAME = "jinear-it";
    private static final String TASK_URL_TEMPLATE = "https://app.jinear.test/{workspaceName}/task/{taskTag}";
    private static final String WORKSPACE_CALENDAR_URL_TEMPLATE = "https://app.jinear.test/{workspaceUsername}/calendar";
    private static final String TASK_TAG = "JIT-12";
    private static final ZonedDateTime ASSIGNED_DATE = ZonedDateTime.parse("2026-03-01T10:00:00Z");
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-03-02T12:30:00Z");

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private TaskTagConverter taskTagConverter;

    private CalendarEventsToICalConverter calendarEventsToICalConverter;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setTaskUrl(TASK_URL_TEMPLATE);
        feProperties.setWorkspaceCalendarUrl(WORKSPACE_CALENDAR_URL_TEMPLATE);
        calendarEventsToICalConverter = new CalendarEventsToICalConverter(
                workspaceRetrieveService,
                feProperties,
                taskTagConverter
        );
    }

    @Test
    void should_map_task_event_with_summary_url_description_and_precise_dates() {
        WorkspaceDto workspaceDto = workspaceDto();
        TaskDto taskDto = new TaskDto();
        CalendarEventDto taskEvent = event("Release planning", CalendarEventSourceType.TASK);
        taskEvent.setRelatedTask(taskDto);
        taskEvent.setDescription(description("Plan the release"));
        taskEvent.setAssignedDate(ASSIGNED_DATE);
        taskEvent.setHasPreciseAssignedDate(Boolean.TRUE);
        taskEvent.setDueDate(DUE_DATE);
        taskEvent.setHasPreciseDueDate(Boolean.TRUE);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);

        ICalendar result = calendarEventsToICalConverter.getICalendar(WORKSPACE_ID, List.of(taskEvent));

        assertThat(result.getEvents()).hasSize(1);
        VEvent event = result.getEvents().get(0);
        assertThat(event.getSummary().getValue()).isEqualTo("Release planning");
        assertThat(event.getUrl().getValue()).isEqualTo("https://app.jinear.test/jinear-it/task/JIT-12");
        assertThat(event.getDescription().getValue()).isEqualTo("Plan the release");
        assertThat(event.getDateStart().getValue().toInstant()).isEqualTo(ASSIGNED_DATE.toInstant());
        assertThat(event.getDateStart().getValue().hasTime()).isTrue();
        assertThat(event.getDateEnd().getValue().toInstant()).isEqualTo(DUE_DATE.toInstant());
        assertThat(event.getDateEnd().getValue().hasTime()).isTrue();
    }

    @Test
    void should_name_the_calendar_after_the_workspace_title() {
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto());

        ICalendar result = calendarEventsToICalConverter.getICalendar(WORKSPACE_ID, List.of());

        assertThat(result.getNames()).hasSize(1);
        assertThat(result.getNames().get(0).getValue()).isEqualTo(WORKSPACE_TITLE);
        assertThat(result.getEvents()).isEmpty();
    }

    @Test
    @Disabled("JIN-646")
    void should_point_the_calendar_url_at_the_workspace_username() {
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto());

        ICalendar result = calendarEventsToICalConverter.getICalendar(WORKSPACE_ID, List.of());

        assertThat(result.getUrl().getValue()).isEqualTo("https://app.jinear.test/jinear-it/calendar");
    }

    @Test
    void should_map_google_event_without_url_and_with_date_only_values() {
        CalendarEventDto googleEvent = event("Holiday", CalendarEventSourceType.GOOGLE_CALENDAR);
        googleEvent.setAssignedDate(ASSIGNED_DATE);
        googleEvent.setDueDate(DUE_DATE);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto());

        ICalendar result = calendarEventsToICalConverter.getICalendar(WORKSPACE_ID, List.of(googleEvent));

        VEvent event = result.getEvents().get(0);
        assertThat(event.getUrl()).isNull();
        assertThat(event.getDateStart().getValue().hasTime()).isFalse();
        assertThat(event.getDateEnd().getValue().hasTime()).isFalse();
        verifyNoInteractions(taskTagConverter);
    }

    @Test
    void should_skip_dates_and_description_when_event_has_none() {
        CalendarEventDto undatedEvent = event("Someday", CalendarEventSourceType.GOOGLE_CALENDAR);
        CalendarEventDto eventWithEmptyDescription = event("Empty description", CalendarEventSourceType.GOOGLE_CALENDAR);
        eventWithEmptyDescription.setDescription(new RichTextDto());
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto());

        ICalendar result = calendarEventsToICalConverter.getICalendar(WORKSPACE_ID, List.of(undatedEvent, eventWithEmptyDescription));

        assertThat(result.getEvents()).hasSize(2);
        assertThat(result.getEvents()).allSatisfy(event -> {
            assertThat(event.getDateStart()).isNull();
            assertThat(event.getDateEnd()).isNull();
            assertThat(event.getDescription()).isNull();
        });
    }

    @Test
    void should_write_ical_text_with_calendar_and_events() {
        CalendarEventDto googleEvent = event("Holiday", CalendarEventSourceType.GOOGLE_CALENDAR);
        googleEvent.setAssignedDate(ASSIGNED_DATE);
        googleEvent.setHasPreciseAssignedDate(Boolean.TRUE);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto());

        String result = calendarEventsToICalConverter.getICalendarString(WORKSPACE_ID, List.of(googleEvent));

        assertThat(result).startsWith("BEGIN:VCALENDAR");
        assertThat(result).contains("NAME:Jinear IT");
        assertThat(result).contains("BEGIN:VEVENT");
        assertThat(result).contains("SUMMARY:Holiday");
        assertThat(result).contains("DTSTART:20260301T100000Z");
        assertThat(result).contains("END:VEVENT");
        assertThat(result).contains("END:VCALENDAR");
    }

    private WorkspaceDto workspaceDto() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        workspaceDto.setTitle(WORKSPACE_TITLE);
        workspaceDto.setUsername(WORKSPACE_USERNAME);
        return workspaceDto;
    }

    private CalendarEventDto event(String title, CalendarEventSourceType sourceType) {
        CalendarEventDto calendarEventDto = new CalendarEventDto();
        calendarEventDto.setTitle(title);
        calendarEventDto.setCalendarEventSourceType(sourceType);
        return calendarEventDto;
    }

    private RichTextDto description(String value) {
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setValue(value);
        return richTextDto;
    }
}
