package co.jinear.core.service.google.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.calendar.ExternalCalendarSourceDto;
import co.jinear.core.service.cache.InMemoryCacheService;
import co.jinear.core.system.gcloud.googleapis.model.calendar.request.RetrieveEventListRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleCalendarInMemoryCacheServiceTest extends BaseTest {

    private static final String GOOGLE_USER_INFO_ID = "google-user-1";
    private static final String CALENDAR_SOURCE_ID = "calendar-source-1";
    private static final String SOURCE_LIST_KEY = "jinear:gcal:calendar-infos:google-user-1";
    private static final String SOURCE_KEY = "jinear:gcal:calendar:calendar-source-1";
    private static final long TWO_MINUTES_IN_SECONDS = 120L;

    @Mock
    private InMemoryCacheService inMemoryCacheService;

    private GoogleCalendarInMemoryCacheService googleCalendarInMemoryCacheService;

    @BeforeEach
    void setUp() {
        googleCalendarInMemoryCacheService = new GoogleCalendarInMemoryCacheService(inMemoryCacheService);
    }

    @Test
    void should_report_cached_calendar_source_list_when_the_key_exists() {
        when(inMemoryCacheService.hasKey(SOURCE_LIST_KEY)).thenReturn(true);

        boolean result = googleCalendarInMemoryCacheService.hasCachedCalendarSourceList(GOOGLE_USER_INFO_ID);

        assertThat(result).isTrue();
    }

    @Test
    void should_report_no_cached_calendar_source_list_when_the_key_is_missing() {
        when(inMemoryCacheService.hasKey(SOURCE_LIST_KEY)).thenReturn(false);

        boolean result = googleCalendarInMemoryCacheService.hasCachedCalendarSourceList(GOOGLE_USER_INFO_ID);

        assertThat(result).isFalse();
    }

    @Test
    void should_cache_calendar_source_list_for_two_minutes_and_return_it() {
        List<ExternalCalendarSourceDto> sources = List.of(new ExternalCalendarSourceDto());

        List<ExternalCalendarSourceDto> result = googleCalendarInMemoryCacheService.cacheCalendarSourceList(GOOGLE_USER_INFO_ID, sources);

        assertThat(result).isSameAs(sources);
        verify(inMemoryCacheService).put(SOURCE_LIST_KEY, sources, TWO_MINUTES_IN_SECONDS);
    }

    @Test
    void should_get_cached_calendar_source_list() {
        List<ExternalCalendarSourceDto> sources = List.of(new ExternalCalendarSourceDto());
        when(inMemoryCacheService.get(SOURCE_LIST_KEY)).thenReturn(sources);

        List<ExternalCalendarSourceDto> result = googleCalendarInMemoryCacheService.getCachedCalendarSourceList(GOOGLE_USER_INFO_ID);

        assertThat(result).isSameAs(sources);
    }

    @Test
    void should_report_cached_calendar_event_list_by_the_request_key() {
        RetrieveEventListRequest request = eventListRequest();
        String eventListKey = "jinear:gcal:calendar-events:" + request;
        when(inMemoryCacheService.hasKey(eventListKey)).thenReturn(true);

        boolean result = googleCalendarInMemoryCacheService.hasCachedCalendarEventList(request);

        assertThat(result).isTrue();
    }

    @Test
    void should_report_no_cached_calendar_event_list_for_another_request() {
        RetrieveEventListRequest request = eventListRequest();
        RetrieveEventListRequest otherRequest = eventListRequest();
        otherRequest.setTimeMax("2026-04-30T00:00:00Z");
        String otherEventListKey = "jinear:gcal:calendar-events:" + otherRequest;

        boolean result = googleCalendarInMemoryCacheService.hasCachedCalendarEventList(otherRequest);

        assertThat(result).isFalse();
        verify(inMemoryCacheService).hasKey(otherEventListKey);
        assertThat(otherEventListKey).isNotEqualTo("jinear:gcal:calendar-events:" + request);
    }

    @Test
    void should_cache_calendar_event_list_for_two_minutes_and_return_it() {
        RetrieveEventListRequest request = eventListRequest();
        String eventListKey = "jinear:gcal:calendar-events:" + request;
        List<CalendarEventDto> events = List.of(new CalendarEventDto());

        List<CalendarEventDto> result = googleCalendarInMemoryCacheService.cacheCalendarEventList(request, events);

        assertThat(result).isSameAs(events);
        verify(inMemoryCacheService).put(eventListKey, events, TWO_MINUTES_IN_SECONDS);
    }

    @Test
    void should_get_cached_calendar_event_list() {
        RetrieveEventListRequest request = eventListRequest();
        String eventListKey = "jinear:gcal:calendar-events:" + request;
        List<CalendarEventDto> events = List.of(new CalendarEventDto());
        when(inMemoryCacheService.get(eventListKey)).thenReturn(events);

        List<CalendarEventDto> result = googleCalendarInMemoryCacheService.getCachedCalendarEventList(request);

        assertThat(result).isSameAs(events);
    }

    @Test
    void should_report_cached_calendar_source_when_the_key_exists() {
        when(inMemoryCacheService.hasKey(SOURCE_KEY)).thenReturn(true);

        boolean result = googleCalendarInMemoryCacheService.hasCachedCalendarSource(CALENDAR_SOURCE_ID);

        assertThat(result).isTrue();
    }

    @Test
    void should_cache_calendar_source_for_two_minutes_and_return_it() {
        ExternalCalendarSourceDto source = new ExternalCalendarSourceDto();

        ExternalCalendarSourceDto result = googleCalendarInMemoryCacheService.cacheCalendarSource(CALENDAR_SOURCE_ID, source);

        assertThat(result).isSameAs(source);
        verify(inMemoryCacheService).put(SOURCE_KEY, source, TWO_MINUTES_IN_SECONDS);
    }

    @Test
    @Disabled("JIN-643")
    void should_get_cached_calendar_source() {
        ExternalCalendarSourceDto source = new ExternalCalendarSourceDto();
        when(inMemoryCacheService.get(SOURCE_KEY)).thenReturn(source);

        ExternalCalendarSourceDto result = googleCalendarInMemoryCacheService.getCachedCalendarSource(CALENDAR_SOURCE_ID);

        assertThat(result).isSameAs(source);
    }

    @Test
    void should_clear_every_cached_entry_that_contains_the_calendar_source_id() {
        googleCalendarInMemoryCacheService.clearCalendarEventListCache(CALENDAR_SOURCE_ID);

        verify(inMemoryCacheService).removeIfKeyContains(CALENDAR_SOURCE_ID);
    }

    private RetrieveEventListRequest eventListRequest() {
        RetrieveEventListRequest request = new RetrieveEventListRequest();
        request.setCalendarSourceId(CALENDAR_SOURCE_ID);
        request.setTimeMin("2026-03-01T00:00:00Z");
        request.setTimeMax("2026-03-31T00:00:00Z");
        return request;
    }
}
