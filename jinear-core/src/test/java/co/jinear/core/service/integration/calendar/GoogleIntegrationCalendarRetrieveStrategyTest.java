package co.jinear.core.service.integration.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.calendar.GoogleCalendarEventInfoToCalendarEventDtoConverter;
import co.jinear.core.converter.google.calendar.GoogleCalendarInfoToExternalCalendarSourceDtoConverter;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.calendar.ExternalCalendarSourceDto;
import co.jinear.core.model.dto.google.GoogleTokenDto;
import co.jinear.core.model.dto.google.GoogleUserInfoDto;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.vo.calendar.InitializeExternalEventVo;
import co.jinear.core.model.vo.calendar.MoveExternalEventVo;
import co.jinear.core.model.vo.calendar.UpdateExternalEventDatesVo;
import co.jinear.core.model.vo.calendar.UpdateExternalEventTitleDescriptionVo;
import co.jinear.core.service.google.GoogleTokenValidatedRetrieveService;
import co.jinear.core.service.google.calendar.GoogleCalendarInMemoryCacheService;
import co.jinear.core.system.gcloud.googleapis.GoogleApisClient;
import co.jinear.core.system.gcloud.googleapis.model.calendar.request.RetrieveEventListRequest;
import co.jinear.core.system.gcloud.googleapis.model.calendar.response.GoogleCalendarEventListResponse;
import co.jinear.core.system.gcloud.googleapis.model.calendar.response.GoogleCalendarListResponse;
import co.jinear.core.system.gcloud.googleapis.model.calendar.vo.GoogleCalendarEventDate;
import co.jinear.core.system.gcloud.googleapis.model.calendar.vo.GoogleCalendarEventInfo;
import co.jinear.core.system.gcloud.googleapis.model.calendar.vo.GoogleCalendarInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class GoogleIntegrationCalendarRetrieveStrategyTest extends BaseTest {

    private static final String GOOGLE_USER_INFO_ID = "google-user-1";
    private static final String ACCESS_TOKEN = "access-token-1";
    private static final String CALENDAR_SOURCE_ID = "calendar-source-1";
    private static final String TARGET_CALENDAR_SOURCE_ID = "calendar-source-2";
    private static final String EVENT_ID = "event-1";
    private static final String EVENT_TIME_ZONE = "Europe/Istanbul";

    @Mock
    private GoogleTokenValidatedRetrieveService googleTokenValidatedRetrieveService;
    @Mock
    private GoogleApisClient googleApisClient;
    @Mock
    private GoogleCalendarInMemoryCacheService googleCalendarInMemoryCacheService;
    @Mock
    private GoogleCalendarInfoToExternalCalendarSourceDtoConverter googleCalendarInfoToExternalCalendarSourceDtoConverter;
    @Mock
    private GoogleCalendarEventInfoToCalendarEventDtoConverter googleCalendarEventInfoToCalendarEventDtoConverter;

    private GoogleIntegrationCalendarRetrieveStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new GoogleIntegrationCalendarRetrieveStrategy(
                googleTokenValidatedRetrieveService,
                googleApisClient,
                googleCalendarInMemoryCacheService,
                googleCalendarInfoToExternalCalendarSourceDtoConverter,
                googleCalendarEventInfoToCalendarEventDtoConverter
        );
    }

    @Test
    void should_support_the_google_provider() {
        IntegrationProvider result = strategy.getProvider();

        assertThat(result).isEqualTo(IntegrationProvider.GOOGLE);
    }

    @Test
    void should_return_cached_calendar_source_without_calling_google() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        ExternalCalendarSourceDto cachedSource = new ExternalCalendarSourceDto();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSource(CALENDAR_SOURCE_ID)).thenReturn(true);
        when(googleCalendarInMemoryCacheService.getCachedCalendarSource(CALENDAR_SOURCE_ID)).thenReturn(cachedSource);

        ExternalCalendarSourceDto result = strategy.retrieveCalendarSource(integrationInfoDto, CALENDAR_SOURCE_ID);

        assertThat(result).isSameAs(cachedSource);
        verifyNoInteractions(googleApisClient, googleTokenValidatedRetrieveService);
    }

    @Test
    void should_retrieve_convert_and_cache_calendar_source_when_it_is_not_cached() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarInfo googleCalendarInfo = new GoogleCalendarInfo();
        ExternalCalendarSourceDto convertedSource = new ExternalCalendarSourceDto();
        stubValidatedToken();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSource(CALENDAR_SOURCE_ID)).thenReturn(false);
        when(googleApisClient.retrieveCalendar(ACCESS_TOKEN, CALENDAR_SOURCE_ID)).thenReturn(googleCalendarInfo);
        when(googleCalendarInfoToExternalCalendarSourceDtoConverter.convert(googleCalendarInfo)).thenReturn(convertedSource);
        when(googleCalendarInMemoryCacheService.cacheCalendarSource(CALENDAR_SOURCE_ID, convertedSource)).thenReturn(convertedSource);

        ExternalCalendarSourceDto result = strategy.retrieveCalendarSource(integrationInfoDto, CALENDAR_SOURCE_ID);

        assertThat(result).isSameAs(convertedSource);
    }

    @Test
    void should_return_null_calendar_source_when_integration_has_no_google_user() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSource(CALENDAR_SOURCE_ID)).thenReturn(false);

        ExternalCalendarSourceDto result = strategy.retrieveCalendarSource(integrationInfoDto, CALENDAR_SOURCE_ID);

        assertThat(result).isNull();
        verifyNoInteractions(googleApisClient, googleTokenValidatedRetrieveService);
    }

    @Test
    void should_return_cached_calendar_source_list_of_the_google_user() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        List<ExternalCalendarSourceDto> cachedSources = List.of(new ExternalCalendarSourceDto());
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSourceList(GOOGLE_USER_INFO_ID)).thenReturn(true);
        when(googleCalendarInMemoryCacheService.getCachedCalendarSourceList(GOOGLE_USER_INFO_ID)).thenReturn(cachedSources);

        List<ExternalCalendarSourceDto> result = strategy.retrieveCalendarSources(integrationInfoDto);

        assertThat(result).isSameAs(cachedSources);
        verifyNoInteractions(googleApisClient);
    }

    @Test
    void should_retrieve_convert_and_cache_calendar_source_list_when_it_is_not_cached() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarInfo firstCalendarInfo = new GoogleCalendarInfo();
        GoogleCalendarInfo secondCalendarInfo = new GoogleCalendarInfo();
        GoogleCalendarListResponse listResponse = new GoogleCalendarListResponse();
        listResponse.setItems(List.of(firstCalendarInfo, secondCalendarInfo));
        ExternalCalendarSourceDto firstSource = new ExternalCalendarSourceDto();
        ExternalCalendarSourceDto secondSource = new ExternalCalendarSourceDto();
        List<ExternalCalendarSourceDto> sources = List.of(firstSource, secondSource);
        stubValidatedToken();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSourceList(GOOGLE_USER_INFO_ID)).thenReturn(false);
        when(googleApisClient.retrieveCalendarList(ACCESS_TOKEN)).thenReturn(listResponse);
        when(googleCalendarInfoToExternalCalendarSourceDtoConverter.convert(firstCalendarInfo)).thenReturn(firstSource);
        when(googleCalendarInfoToExternalCalendarSourceDtoConverter.convert(secondCalendarInfo)).thenReturn(secondSource);
        when(googleCalendarInMemoryCacheService.cacheCalendarSourceList(GOOGLE_USER_INFO_ID, sources)).thenReturn(sources);

        List<ExternalCalendarSourceDto> result = strategy.retrieveCalendarSources(integrationInfoDto);

        assertThat(result).containsExactly(firstSource, secondSource);
    }

    @Test
    void should_return_empty_calendar_source_list_when_google_call_fails() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSourceList(GOOGLE_USER_INFO_ID)).thenReturn(false);
        when(googleTokenValidatedRetrieveService.retrieveValidatedToken(GOOGLE_USER_INFO_ID)).thenThrow(new IllegalStateException());

        List<ExternalCalendarSourceDto> result = strategy.retrieveCalendarSources(integrationInfoDto);

        assertThat(result).isEmpty();
    }

    @Test
    void should_return_empty_calendar_source_list_when_integration_has_no_google_user() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();

        List<ExternalCalendarSourceDto> result = strategy.retrieveCalendarSources(integrationInfoDto);

        assertThat(result).isEmpty();
        verifyNoInteractions(googleApisClient, googleTokenValidatedRetrieveService);
    }

    @Test
    void should_return_empty_calendar_source_list_when_google_returns_no_calendars() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarListResponse listResponse = new GoogleCalendarListResponse();
        stubValidatedToken();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSourceList(GOOGLE_USER_INFO_ID)).thenReturn(false);
        when(googleApisClient.retrieveCalendarList(ACCESS_TOKEN)).thenReturn(listResponse);

        List<ExternalCalendarSourceDto> result = strategy.retrieveCalendarSources(integrationInfoDto);

        assertThat(result).isEmpty();
    }

    @Test
    void should_return_cached_calendar_events_without_calling_google() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        RetrieveEventListRequest request = eventListRequest();
        List<CalendarEventDto> cachedEvents = List.of(new CalendarEventDto());
        when(googleCalendarInMemoryCacheService.hasCachedCalendarEventList(request)).thenReturn(true);
        when(googleCalendarInMemoryCacheService.getCachedCalendarEventList(request)).thenReturn(cachedEvents);

        List<CalendarEventDto> result = strategy.retrieveCalendarEvents(integrationInfoDto, request);

        assertThat(result).isSameAs(cachedEvents);
        verifyNoInteractions(googleApisClient);
    }

    @Test
    void should_retrieve_convert_and_cache_calendar_events_when_they_are_not_cached() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        RetrieveEventListRequest request = eventListRequest();
        GoogleCalendarEventInfo firstEventInfo = new GoogleCalendarEventInfo();
        GoogleCalendarEventInfo secondEventInfo = new GoogleCalendarEventInfo();
        GoogleCalendarEventListResponse listResponse = new GoogleCalendarEventListResponse();
        listResponse.setItems(List.of(firstEventInfo, secondEventInfo));
        CalendarEventDto firstEvent = new CalendarEventDto();
        CalendarEventDto secondEvent = new CalendarEventDto();
        List<CalendarEventDto> events = List.of(firstEvent, secondEvent);
        stubValidatedToken();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarEventList(request)).thenReturn(false);
        when(googleApisClient.retrieveEventList(ACCESS_TOKEN, request)).thenReturn(listResponse);
        when(googleCalendarEventInfoToCalendarEventDtoConverter.mapCalendarEventToCalendarEventDto(CALENDAR_SOURCE_ID, listResponse, firstEventInfo)).thenReturn(firstEvent);
        when(googleCalendarEventInfoToCalendarEventDtoConverter.mapCalendarEventToCalendarEventDto(CALENDAR_SOURCE_ID, listResponse, secondEventInfo)).thenReturn(secondEvent);
        when(googleCalendarInMemoryCacheService.cacheCalendarEventList(request, events)).thenReturn(events);

        List<CalendarEventDto> result = strategy.retrieveCalendarEvents(integrationInfoDto, request);

        assertThat(result).containsExactly(firstEvent, secondEvent);
    }

    @Test
    void should_return_empty_calendar_events_when_integration_has_no_google_user() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        RetrieveEventListRequest request = eventListRequest();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarEventList(request)).thenReturn(false);

        List<CalendarEventDto> result = strategy.retrieveCalendarEvents(integrationInfoDto, request);

        assertThat(result).isEmpty();
        verifyNoInteractions(googleApisClient);
    }

    @Test
    void should_retrieve_single_event_converted_with_its_calendar_source() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        ExternalCalendarSourceDto cachedSource = new ExternalCalendarSourceDto();
        GoogleCalendarEventInfo eventInfo = new GoogleCalendarEventInfo();
        CalendarEventDto eventDto = new CalendarEventDto();
        stubValidatedToken();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSource(CALENDAR_SOURCE_ID)).thenReturn(true);
        when(googleCalendarInMemoryCacheService.getCachedCalendarSource(CALENDAR_SOURCE_ID)).thenReturn(cachedSource);
        when(googleApisClient.retrieveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID)).thenReturn(eventInfo);
        when(googleCalendarEventInfoToCalendarEventDtoConverter.mapCalendarEventToCalendarEventDto(cachedSource, eventInfo)).thenReturn(eventDto);

        CalendarEventDto result = strategy.retrieveCalendarEvent(integrationInfoDto, CALENDAR_SOURCE_ID, EVENT_ID);

        assertThat(result).isSameAs(eventDto);
    }

    @Test
    void should_return_null_single_event_when_integration_has_no_google_user() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        when(googleCalendarInMemoryCacheService.hasCachedCalendarSource(CALENDAR_SOURCE_ID)).thenReturn(false);

        CalendarEventDto result = strategy.retrieveCalendarEvent(integrationInfoDto, CALENDAR_SOURCE_ID, EVENT_ID);

        assertThat(result).isNull();
        verifyNoInteractions(googleApisClient);
    }

    @Test
    void should_insert_precise_event_with_utc_date_times_and_clear_the_calendar_cache() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        InitializeExternalEventVo vo = initializeVo(Boolean.TRUE, Boolean.TRUE);
        ArgumentCaptor<GoogleCalendarEventInfo> eventCaptor = ArgumentCaptor.forClass(GoogleCalendarEventInfo.class);
        stubValidatedToken();

        strategy.insertCalendarEvent(integrationInfoDto, vo);

        InOrder inOrder = Mockito.inOrder(googleApisClient, googleCalendarInMemoryCacheService);
        inOrder.verify(googleApisClient).initializeEvent(Mockito.eq(ACCESS_TOKEN), Mockito.eq(CALENDAR_SOURCE_ID), eventCaptor.capture());
        inOrder.verify(googleCalendarInMemoryCacheService).clearCalendarEventListCache(CALENDAR_SOURCE_ID);
        GoogleCalendarEventInfo sentEvent = eventCaptor.getValue();
        assertThat(sentEvent.getSummary()).isEqualTo("Design review");
        assertThat(sentEvent.getDescription()).isEqualTo("Review the design");
        assertThat(sentEvent.getLocation()).isEqualTo("Office");
        assertThat(sentEvent.getStart().getDateTime()).isEqualTo("2026-03-01T10:00:00Z");
        assertThat(sentEvent.getStart().getDate()).isNull();
        assertThat(sentEvent.getEnd().getDateTime()).isEqualTo("2026-03-03T12:00:00Z");
        assertThat(sentEvent.getEnd().getDate()).isNull();
    }

    @Test
    void should_insert_event_with_dates_only_when_dates_are_not_precise() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        InitializeExternalEventVo vo = initializeVo(Boolean.FALSE, null);
        ArgumentCaptor<GoogleCalendarEventInfo> eventCaptor = ArgumentCaptor.forClass(GoogleCalendarEventInfo.class);
        stubValidatedToken();

        strategy.insertCalendarEvent(integrationInfoDto, vo);

        verify(googleApisClient).initializeEvent(Mockito.eq(ACCESS_TOKEN), Mockito.eq(CALENDAR_SOURCE_ID), eventCaptor.capture());
        GoogleCalendarEventInfo sentEvent = eventCaptor.getValue();
        assertThat(sentEvent.getStart().getDate()).isEqualTo("2026-03-01");
        assertThat(sentEvent.getStart().getDateTime()).isNull();
        assertThat(sentEvent.getEnd().getDate()).isEqualTo("2026-03-03");
        assertThat(sentEvent.getEnd().getDateTime()).isNull();
    }

    @Test
    void should_fail_to_insert_event_when_integration_has_no_google_user() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        InitializeExternalEventVo vo = initializeVo(Boolean.TRUE, Boolean.TRUE);

        assertThatThrownBy(() -> strategy.insertCalendarEvent(integrationInfoDto, vo)).isInstanceOf(NoSuchElementException.class);

        verifyNoInteractions(googleApisClient, googleCalendarInMemoryCacheService);
    }

    @Test
    void should_move_event_and_clear_the_cache_of_both_calendars() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        MoveExternalEventVo vo = new MoveExternalEventVo();
        vo.setCalendarSourceId(CALENDAR_SOURCE_ID);
        vo.setTargetCalendarSourceId(TARGET_CALENDAR_SOURCE_ID);
        vo.setEventId(EVENT_ID);
        stubValidatedToken();

        strategy.moveCalendarEvent(integrationInfoDto, vo);

        verify(googleApisClient).moveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID, TARGET_CALENDAR_SOURCE_ID);
        verify(googleCalendarInMemoryCacheService).clearCalendarEventListCache(CALENDAR_SOURCE_ID);
        verify(googleCalendarInMemoryCacheService).clearCalendarEventListCache(TARGET_CALENDAR_SOURCE_ID);
    }

    @Test
    void should_fail_to_move_event_when_integration_has_no_google_user() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        MoveExternalEventVo vo = new MoveExternalEventVo();

        assertThatThrownBy(() -> strategy.moveCalendarEvent(integrationInfoDto, vo)).isInstanceOf(NoSuchElementException.class);

        verifyNoInteractions(googleApisClient, googleCalendarInMemoryCacheService);
    }

    @Test
    void should_update_event_dates_with_precise_values_in_the_time_zone_of_the_event() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarEventInfo currentEvent = currentEvent();
        UpdateExternalEventDatesVo vo = updateDatesVo(Boolean.TRUE, Boolean.TRUE);
        ArgumentCaptor<GoogleCalendarEventInfo> eventCaptor = ArgumentCaptor.forClass(GoogleCalendarEventInfo.class);
        stubValidatedToken();
        when(googleApisClient.retrieveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID)).thenReturn(currentEvent);

        strategy.updateCalendarEventDates(integrationInfoDto, vo);

        verify(googleApisClient).updateEvent(Mockito.eq(ACCESS_TOKEN), Mockito.eq(CALENDAR_SOURCE_ID), eventCaptor.capture());
        verify(googleCalendarInMemoryCacheService).clearCalendarEventListCache(CALENDAR_SOURCE_ID);
        GoogleCalendarEventInfo sentEvent = eventCaptor.getValue();
        assertThat(sentEvent.getStart().getDateTime()).isEqualTo("2026-03-01T10:00:00Z");
        assertThat(sentEvent.getStart().getTimeZone()).isEqualTo(EVENT_TIME_ZONE);
        assertThat(sentEvent.getEnd().getDateTime()).isEqualTo("2026-03-03T12:00:00Z");
        assertThat(sentEvent.getEnd().getTimeZone()).isEqualTo(EVENT_TIME_ZONE);
    }

    @Test
    void should_update_event_start_with_a_date_in_the_time_zone_of_the_event_when_it_is_not_precise() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarEventInfo currentEvent = currentEvent();
        UpdateExternalEventDatesVo vo = updateDatesVo(Boolean.FALSE, Boolean.TRUE);
        vo.setAssignedDate(ZonedDateTime.parse("2026-03-01T22:30:00Z"));
        ArgumentCaptor<GoogleCalendarEventInfo> eventCaptor = ArgumentCaptor.forClass(GoogleCalendarEventInfo.class);
        stubValidatedToken();
        when(googleApisClient.retrieveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID)).thenReturn(currentEvent);

        strategy.updateCalendarEventDates(integrationInfoDto, vo);

        verify(googleApisClient).updateEvent(Mockito.eq(ACCESS_TOKEN), Mockito.eq(CALENDAR_SOURCE_ID), eventCaptor.capture());
        GoogleCalendarEventInfo sentEvent = eventCaptor.getValue();
        assertThat(sentEvent.getStart().getDate()).isEqualTo("2026-03-02");
        assertThat(sentEvent.getStart().getDateTime()).isNull();
    }

    @Test
    void should_update_event_end_date_to_the_day_after_the_due_date_when_it_is_not_precise() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarEventInfo currentEvent = currentEvent();
        UpdateExternalEventDatesVo vo = updateDatesVo(Boolean.FALSE, Boolean.FALSE);
        ArgumentCaptor<GoogleCalendarEventInfo> eventCaptor = ArgumentCaptor.forClass(GoogleCalendarEventInfo.class);
        stubValidatedToken();
        when(googleApisClient.retrieveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID)).thenReturn(currentEvent);

        strategy.updateCalendarEventDates(integrationInfoDto, vo);

        verify(googleApisClient).updateEvent(Mockito.eq(ACCESS_TOKEN), Mockito.eq(CALENDAR_SOURCE_ID), eventCaptor.capture());
        GoogleCalendarEventInfo sentEvent = eventCaptor.getValue();
        assertThat(sentEvent.getStart().getDate()).isEqualTo("2026-03-01");
        assertThat(sentEvent.getEnd().getDate()).isEqualTo("2026-03-04");
        assertThat(sentEvent.getEnd().getDateTime()).isNull();
    }

    @Test
    void should_end_a_one_day_event_on_the_next_day_when_dates_are_not_precise() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarEventInfo currentEvent = currentEvent();
        UpdateExternalEventDatesVo vo = updateDatesVo(Boolean.FALSE, Boolean.FALSE);
        vo.setDueDate(vo.getAssignedDate());
        ArgumentCaptor<GoogleCalendarEventInfo> eventCaptor = ArgumentCaptor.forClass(GoogleCalendarEventInfo.class);
        stubValidatedToken();
        when(googleApisClient.retrieveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID)).thenReturn(currentEvent);

        strategy.updateCalendarEventDates(integrationInfoDto, vo);

        verify(googleApisClient).updateEvent(Mockito.eq(ACCESS_TOKEN), Mockito.eq(CALENDAR_SOURCE_ID), eventCaptor.capture());
        GoogleCalendarEventInfo sentEvent = eventCaptor.getValue();
        assertThat(sentEvent.getStart().getDate()).isEqualTo("2026-03-01");
        assertThat(sentEvent.getEnd().getDate()).isEqualTo("2026-03-02");
    }

    @Test
    void should_update_event_title_and_description_and_clear_the_calendar_cache() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarEventInfo currentEvent = currentEvent();
        currentEvent.setSummary("Old title");
        currentEvent.setDescription("Old description");
        UpdateExternalEventTitleDescriptionVo vo = new UpdateExternalEventTitleDescriptionVo();
        vo.setCalendarSourceId(CALENDAR_SOURCE_ID);
        vo.setCalendarEventId(EVENT_ID);
        vo.setTitle("New title");
        vo.setDescription("New description");
        stubValidatedToken();
        when(googleApisClient.retrieveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID)).thenReturn(currentEvent);

        strategy.updateCalendarEventTitleDescription(integrationInfoDto, vo);

        verify(googleApisClient).updateEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, currentEvent);
        verify(googleCalendarInMemoryCacheService).clearCalendarEventListCache(CALENDAR_SOURCE_ID);
        assertThat(currentEvent.getSummary()).isEqualTo("New title");
        assertThat(currentEvent.getDescription()).isEqualTo("New description");
    }

    @Test
    void should_keep_event_title_and_description_when_the_update_has_none() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        GoogleCalendarEventInfo currentEvent = currentEvent();
        currentEvent.setSummary("Old title");
        currentEvent.setDescription("Old description");
        UpdateExternalEventTitleDescriptionVo vo = new UpdateExternalEventTitleDescriptionVo();
        vo.setCalendarSourceId(CALENDAR_SOURCE_ID);
        vo.setCalendarEventId(EVENT_ID);
        stubValidatedToken();
        when(googleApisClient.retrieveEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID)).thenReturn(currentEvent);

        strategy.updateCalendarEventTitleDescription(integrationInfoDto, vo);

        verify(googleApisClient).updateEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, currentEvent);
        assertThat(currentEvent.getSummary()).isEqualTo("Old title");
        assertThat(currentEvent.getDescription()).isEqualTo("Old description");
    }

    @Test
    void should_delete_event_and_clear_the_calendar_cache() {
        IntegrationInfoDto integrationInfoDto = integrationInfoDto();
        stubValidatedToken();

        strategy.deleteCalendarEvent(integrationInfoDto, CALENDAR_SOURCE_ID, EVENT_ID);

        verify(googleApisClient).deleteEvent(ACCESS_TOKEN, CALENDAR_SOURCE_ID, EVENT_ID);
        verify(googleCalendarInMemoryCacheService).clearCalendarEventListCache(CALENDAR_SOURCE_ID);
    }

    @Test
    void should_do_nothing_when_deleting_event_of_integration_without_google_user() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();

        strategy.deleteCalendarEvent(integrationInfoDto, CALENDAR_SOURCE_ID, EVENT_ID);

        verifyNoInteractions(googleApisClient, googleCalendarInMemoryCacheService);
        verifyNoMoreInteractions(googleTokenValidatedRetrieveService);
    }

    private void stubValidatedToken() {
        GoogleTokenDto googleTokenDto = new GoogleTokenDto();
        googleTokenDto.setAccessToken(ACCESS_TOKEN);
        when(googleTokenValidatedRetrieveService.retrieveValidatedToken(GOOGLE_USER_INFO_ID)).thenReturn(googleTokenDto);
    }

    private IntegrationInfoDto integrationInfoDto() {
        GoogleUserInfoDto googleUserInfoDto = new GoogleUserInfoDto();
        googleUserInfoDto.setGoogleUserInfoId(GOOGLE_USER_INFO_ID);
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        integrationInfoDto.setGoogleUserInfo(googleUserInfoDto);
        return integrationInfoDto;
    }

    private RetrieveEventListRequest eventListRequest() {
        RetrieveEventListRequest request = new RetrieveEventListRequest();
        request.setCalendarSourceId(CALENDAR_SOURCE_ID);
        return request;
    }

    private InitializeExternalEventVo initializeVo(Boolean hasPreciseAssignedDate, Boolean hasPreciseDueDate) {
        InitializeExternalEventVo vo = new InitializeExternalEventVo();
        vo.setCalendarSourceId(CALENDAR_SOURCE_ID);
        vo.setSummary("Design review");
        vo.setDescription("Review the design");
        vo.setLocation("Office");
        vo.setAssignedDate(ZonedDateTime.parse("2026-03-01T10:00:00Z"));
        vo.setDueDate(ZonedDateTime.parse("2026-03-03T12:00:00Z"));
        vo.setHasPreciseAssignedDate(hasPreciseAssignedDate);
        vo.setHasPreciseDueDate(hasPreciseDueDate);
        return vo;
    }

    private UpdateExternalEventDatesVo updateDatesVo(Boolean hasPreciseAssignedDate, Boolean hasPreciseDueDate) {
        UpdateExternalEventDatesVo vo = new UpdateExternalEventDatesVo();
        vo.setCalendarSourceId(CALENDAR_SOURCE_ID);
        vo.setCalendarEventId(EVENT_ID);
        vo.setAssignedDate(ZonedDateTime.parse("2026-03-01T10:00:00Z"));
        vo.setDueDate(ZonedDateTime.parse("2026-03-03T12:00:00Z"));
        vo.setHasPreciseAssignedDate(hasPreciseAssignedDate);
        vo.setHasPreciseDueDate(hasPreciseDueDate);
        return vo;
    }

    private GoogleCalendarEventInfo currentEvent() {
        GoogleCalendarEventDate currentStart = new GoogleCalendarEventDate();
        currentStart.setTimeZone(EVENT_TIME_ZONE);
        GoogleCalendarEventDate currentEnd = new GoogleCalendarEventDate();
        currentEnd.setTimeZone(EVENT_TIME_ZONE);
        GoogleCalendarEventInfo currentEvent = new GoogleCalendarEventInfo();
        currentEvent.setStart(currentStart);
        currentEvent.setEnd(currentEnd);
        return currentEvent;
    }
}
