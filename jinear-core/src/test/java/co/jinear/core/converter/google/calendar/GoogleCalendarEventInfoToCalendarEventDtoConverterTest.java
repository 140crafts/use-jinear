package co.jinear.core.converter.google.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.calendar.ExternalCalendarSourceDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.enumtype.calendar.CalendarEventSourceType;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.system.gcloud.googleapis.model.calendar.enumtype.GoogleCalendarAccessRoleType;
import co.jinear.core.system.gcloud.googleapis.model.calendar.response.GoogleCalendarEventListResponse;
import co.jinear.core.system.gcloud.googleapis.model.calendar.vo.GoogleCalendarEventDate;
import co.jinear.core.system.gcloud.googleapis.model.calendar.vo.GoogleCalendarEventInfo;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleCalendarEventInfoToCalendarEventDtoConverterTest extends BaseTest {

    private static final String EVENT_ID = "event-1";
    private static final String EVENT_TITLE = "Design review";
    private static final String EVENT_DESCRIPTION = "Review the new calendar design";
    private static final String EVENT_LINK = "https://www.google.com/calendar/event?eid=abc";
    private static final String CALENDAR_SOURCE_ID = "calendar-source-1";
    private static final String SERVER_TIME_ZONE = ZoneId.systemDefault().getId();

    private final GoogleCalendarEventInfoToCalendarEventDtoConverter converter = new GoogleCalendarEventInfoToCalendarEventDtoConverter();

    @Test
    void should_map_base_values_and_the_given_external_calendar_source() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(dateTime("2026-03-01T10:00:00+03:00"));
        eventInfo.setEnd(dateTime("2026-03-01T11:30:00+03:00"));
        ExternalCalendarSourceDto externalCalendarSourceDto = new ExternalCalendarSourceDto();
        externalCalendarSourceDto.setTimeZone("Europe/Istanbul");

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(externalCalendarSourceDto, eventInfo);

        assertThat(result.getCalendarEventId()).isEqualTo(EVENT_ID);
        assertThat(result.getTitle()).isEqualTo(EVENT_TITLE);
        assertThat(result.getCalendarEventSourceType()).isEqualTo(CalendarEventSourceType.GOOGLE_CALENDAR);
        assertThat(result.getRelatedGoogleCalendarEventInfo()).isSameAs(eventInfo);
        assertThat(result.getExternalLink()).isEqualTo(EVENT_LINK);
        assertThat(result.getExternalCalendarSourceDto()).isSameAs(externalCalendarSourceDto);
    }

    @Test
    void should_map_description_as_task_detail_rich_text_of_the_event() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        ExternalCalendarSourceDto externalCalendarSourceDto = new ExternalCalendarSourceDto();

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(externalCalendarSourceDto, eventInfo);

        RichTextDto description = result.getDescription();
        assertThat(description.getRichTextId()).isEqualTo("event-1-description");
        assertThat(description.getRelatedObjectId()).isEqualTo(EVENT_ID);
        assertThat(description.getType()).isEqualTo(RichTextType.TASK_DETAIL);
        assertThat(description.getValue()).isEqualTo(EVENT_DESCRIPTION);
    }

    @Test
    void should_map_timed_event_with_precise_start_and_end() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(dateTime("2026-03-01T10:00:00+03:00"));
        eventInfo.setEnd(dateTime("2026-03-01T11:30:00+03:00"));
        ExternalCalendarSourceDto externalCalendarSourceDto = new ExternalCalendarSourceDto();
        externalCalendarSourceDto.setTimeZone("Europe/Istanbul");

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(externalCalendarSourceDto, eventInfo);

        assertThat(result.getAssignedDate()).isEqualTo(ZonedDateTime.parse("2026-03-01T10:00:00+03:00"));
        assertThat(result.getDueDate()).isEqualTo(ZonedDateTime.parse("2026-03-01T11:30:00+03:00"));
        assertThat(result.getHasPreciseAssignedDate()).isTrue();
        assertThat(result.getHasPreciseDueDate()).isTrue();
    }

    @Test
    void should_end_all_day_event_on_the_day_before_the_exclusive_end_date_of_google() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(date("2026-03-01"));
        eventInfo.setEnd(date("2026-03-04"));
        ExternalCalendarSourceDto externalCalendarSourceDto = new ExternalCalendarSourceDto();
        externalCalendarSourceDto.setTimeZone(SERVER_TIME_ZONE);

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(externalCalendarSourceDto, eventInfo);

        assertThat(result.getAssignedDate()).isEqualTo(LocalDate.of(2026, 3, 1).atStartOfDay(ZoneId.of(SERVER_TIME_ZONE)));
        assertThat(result.getDueDate()).isEqualTo(LocalDate.of(2026, 3, 3).atStartOfDay(ZoneId.of(SERVER_TIME_ZONE)));
        assertThat(result.getHasPreciseAssignedDate()).isFalse();
        assertThat(result.getHasPreciseDueDate()).isFalse();
    }

    @Test
    void should_keep_end_date_when_it_is_not_after_the_start_date() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(date("2026-03-01"));
        eventInfo.setEnd(date("2026-03-01"));
        ExternalCalendarSourceDto externalCalendarSourceDto = new ExternalCalendarSourceDto();
        externalCalendarSourceDto.setTimeZone(SERVER_TIME_ZONE);

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(externalCalendarSourceDto, eventInfo);

        assertThat(result.getDueDate()).isEqualTo(result.getAssignedDate());
    }

    @Test
    void should_leave_dates_empty_when_event_has_no_end() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(date("2026-03-01"));
        ExternalCalendarSourceDto externalCalendarSourceDto = new ExternalCalendarSourceDto();
        externalCalendarSourceDto.setTimeZone(SERVER_TIME_ZONE);

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(externalCalendarSourceDto, eventInfo);

        assertThat(result.getAssignedDate()).isNotNull();
        assertThat(result.getDueDate()).isNull();
    }

    @Test
    @Disabled("JIN-645")
    void should_start_all_day_event_at_midnight_of_the_calendar_time_zone() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(date("2026-03-01"));
        eventInfo.setEnd(date("2026-03-02"));
        ExternalCalendarSourceDto externalCalendarSourceDto = new ExternalCalendarSourceDto();
        externalCalendarSourceDto.setTimeZone("Pacific/Kiritimati");

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(externalCalendarSourceDto, eventInfo);

        assertThat(result.getAssignedDate()).isEqualTo(LocalDate.of(2026, 3, 1).atStartOfDay(ZoneId.of("Pacific/Kiritimati")));
    }

    @Test
    void should_map_event_of_a_list_response_with_calendar_source_built_from_the_response() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(dateTime("2026-03-01T10:00:00Z"));
        eventInfo.setEnd(dateTime("2026-03-01T11:00:00Z"));
        GoogleCalendarEventListResponse listResponse = new GoogleCalendarEventListResponse();
        listResponse.setSummary("Team calendar");
        listResponse.setDescription("Calendar of the team");
        listResponse.setTimeZone("Europe/Istanbul");
        listResponse.setAccessRole(GoogleCalendarAccessRoleType.reader);

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(CALENDAR_SOURCE_ID, listResponse, eventInfo);

        assertThat(result.getCalendarEventId()).isEqualTo(EVENT_ID);
        assertThat(result.getTitle()).isEqualTo(EVENT_TITLE);
        assertThat(result.getCalendarEventSourceType()).isEqualTo(CalendarEventSourceType.GOOGLE_CALENDAR);
        assertThat(result.getAssignedDate()).isEqualTo(ZonedDateTime.parse("2026-03-01T10:00:00Z"));
        assertThat(result.getHasPreciseAssignedDate()).isTrue();
        ExternalCalendarSourceDto externalCalendarSourceDto = result.getExternalCalendarSourceDto();
        assertThat(externalCalendarSourceDto.getExternalCalendarSourceId()).isEqualTo(CALENDAR_SOURCE_ID);
        assertThat(externalCalendarSourceDto.getSummary()).isEqualTo("Team calendar");
        assertThat(externalCalendarSourceDto.getDescription()).isEqualTo("Calendar of the team");
        assertThat(externalCalendarSourceDto.getTimeZone()).isEqualTo("Europe/Istanbul");
        assertThat(externalCalendarSourceDto.getReadOnly()).isTrue();
    }

    @Test
    void should_mark_source_writable_when_the_response_role_can_write() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        GoogleCalendarEventListResponse listResponse = new GoogleCalendarEventListResponse();
        listResponse.setAccessRole(GoogleCalendarAccessRoleType.writer);

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(CALENDAR_SOURCE_ID, listResponse, eventInfo);

        assertThat(result.getExternalCalendarSourceDto().getReadOnly()).isFalse();
    }

    @Test
    void should_leave_source_read_only_empty_when_the_response_has_no_role() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        GoogleCalendarEventListResponse listResponse = new GoogleCalendarEventListResponse();

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(CALENDAR_SOURCE_ID, listResponse, eventInfo);

        assertThat(result.getExternalCalendarSourceDto().getReadOnly()).isNull();
    }

    @Test
    void should_parse_all_day_event_of_a_list_response_in_the_time_zone_of_the_response() {
        GoogleCalendarEventInfo eventInfo = eventInfo();
        eventInfo.setStart(date("2026-03-01"));
        eventInfo.setEnd(date("2026-03-02"));
        GoogleCalendarEventListResponse listResponse = new GoogleCalendarEventListResponse();
        listResponse.setTimeZone(SERVER_TIME_ZONE);

        CalendarEventDto result = converter.mapCalendarEventToCalendarEventDto(CALENDAR_SOURCE_ID, listResponse, eventInfo);

        assertThat(result.getAssignedDate()).isEqualTo(LocalDate.of(2026, 3, 1).atStartOfDay(ZoneId.of(SERVER_TIME_ZONE)));
        assertThat(result.getDueDate()).isEqualTo(LocalDate.of(2026, 3, 1).atStartOfDay(ZoneId.of(SERVER_TIME_ZONE)));
    }

    private GoogleCalendarEventInfo eventInfo() {
        GoogleCalendarEventInfo eventInfo = new GoogleCalendarEventInfo();
        eventInfo.setId(EVENT_ID);
        eventInfo.setSummary(EVENT_TITLE);
        eventInfo.setDescription(EVENT_DESCRIPTION);
        eventInfo.setHtmlLink(EVENT_LINK);
        return eventInfo;
    }

    private GoogleCalendarEventDate dateTime(String dateTime) {
        GoogleCalendarEventDate eventDate = new GoogleCalendarEventDate();
        eventDate.setDateTime(dateTime);
        return eventDate;
    }

    private GoogleCalendarEventDate date(String date) {
        GoogleCalendarEventDate eventDate = new GoogleCalendarEventDate();
        eventDate.setDate(date);
        return eventDate;
    }
}
