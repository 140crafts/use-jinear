package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.calendar.RetrieveEventListRequestConverter;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.calendar.CalendarMemberDto;
import co.jinear.core.model.dto.calendar.ExternalCalendarSourceDto;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.system.gcloud.googleapis.model.calendar.request.RetrieveEventListRequest;
import co.jinear.core.model.vo.calendar.CalendarEventSearchFilterVo;
import co.jinear.core.service.integration.calendar.IntegrationCalendarRetrieveStrategy;
import co.jinear.core.service.integration.calendar.IntegrationCalendarRetrieveStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CalendarExternalEventRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String CALENDAR_ID = "calendar-1";

    @Mock
    private CalendarMemberRetrieveService calendarMemberRetrieveService;
    @Mock
    private RetrieveEventListRequestConverter retrieveEventListRequestConverter;
    @Mock
    private IntegrationCalendarRetrieveStrategyFactory integrationCalendarRetrieveStrategyFactory;
    @Mock
    private IntegrationCalendarRetrieveStrategy strategy;

    private CalendarExternalEventRetrieveService calendarExternalEventRetrieveService;

    @BeforeEach
    void setUp() {
        calendarExternalEventRetrieveService = new CalendarExternalEventRetrieveService(
                calendarMemberRetrieveService,
                retrieveEventListRequestConverter,
                integrationCalendarRetrieveStrategyFactory
        );
    }

    @Test
    void should_retrieve_events_of_every_calendar_of_the_account_when_no_calendar_is_requested() {
        CalendarEventSearchFilterVo filterVo = buildFilter(null);
        ExternalCalendarSourceDto sourceDto = buildSource("source-1");
        CalendarMemberDto memberDto = buildMember(buildCalendar(List.of(sourceDto)));
        RetrieveEventListRequest listRequest = new RetrieveEventListRequest();
        CalendarEventDto eventDto = new CalendarEventDto();
        when(calendarMemberRetrieveService.retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(memberDto));
        when(retrieveEventListRequestConverter.convert(filterVo, sourceDto)).thenReturn(listRequest);
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);
        when(strategy.retrieveCalendarEvents(memberDto.getCalendar().getIntegrationInfo(), listRequest)).thenReturn(List.of(eventDto));

        List<CalendarEventDto> result = calendarExternalEventRetrieveService.retrieveExternalCalendarTasks(ACCOUNT_ID, filterVo);

        assertThat(result).containsExactly(eventDto);
        assertThat(eventDto.getCalendarId()).isEqualTo(CALENDAR_ID);
        assertThat(eventDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        verify(calendarMemberRetrieveService, never()).retrieveCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID, List.of());
    }

    @Test
    void should_retrieve_events_of_requested_calendars_only_when_calendar_ids_are_given() {
        CalendarEventSearchFilterVo filterVo = buildFilter(List.of(CALENDAR_ID));
        CalendarMemberDto memberDto = buildMember(buildCalendar(List.of()));
        when(calendarMemberRetrieveService.retrieveCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID, List.of(CALENDAR_ID))).thenReturn(List.of(memberDto));

        List<CalendarEventDto> result = calendarExternalEventRetrieveService.retrieveExternalCalendarTasks(ACCOUNT_ID, filterVo);

        assertThat(result).isEmpty();
        verify(calendarMemberRetrieveService, never()).retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_fall_back_to_every_calendar_when_requested_calendar_list_is_empty() {
        CalendarEventSearchFilterVo filterVo = buildFilter(List.of());
        when(calendarMemberRetrieveService.retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of());

        List<CalendarEventDto> result = calendarExternalEventRetrieveService.retrieveExternalCalendarTasks(ACCOUNT_ID, filterVo);

        assertThat(result).isEmpty();
    }

    @Test
    void should_return_no_events_for_a_calendar_without_sources() {
        CalendarEventSearchFilterVo filterVo = buildFilter(null);
        CalendarMemberDto memberDto = buildMember(buildCalendar(null));
        when(calendarMemberRetrieveService.retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(memberDto));

        List<CalendarEventDto> result = calendarExternalEventRetrieveService.retrieveExternalCalendarTasks(ACCOUNT_ID, filterVo);

        assertThat(result).isEmpty();
        verifyNoInteractions(retrieveEventListRequestConverter, integrationCalendarRetrieveStrategyFactory);
    }

    @Test
    void should_merge_events_of_every_source_of_the_calendar() {
        CalendarEventSearchFilterVo filterVo = buildFilter(null);
        ExternalCalendarSourceDto firstSource = buildSource("source-1");
        ExternalCalendarSourceDto secondSource = buildSource("source-2");
        CalendarMemberDto memberDto = buildMember(buildCalendar(List.of(firstSource, secondSource)));
        RetrieveEventListRequest firstRequest = new RetrieveEventListRequest();
        RetrieveEventListRequest secondRequest = new RetrieveEventListRequest();
        firstRequest.setCalendarSourceId("source-1");
        secondRequest.setCalendarSourceId("source-2");
        CalendarEventDto firstEvent = new CalendarEventDto();
        CalendarEventDto secondEvent = new CalendarEventDto();
        firstEvent.setTitle("first");
        secondEvent.setTitle("second");
        IntegrationInfoDto integrationInfoDto = memberDto.getCalendar().getIntegrationInfo();
        when(calendarMemberRetrieveService.retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(memberDto));
        when(retrieveEventListRequestConverter.convert(filterVo, firstSource)).thenReturn(firstRequest);
        when(retrieveEventListRequestConverter.convert(filterVo, secondSource)).thenReturn(secondRequest);
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);
        when(strategy.retrieveCalendarEvents(integrationInfoDto, firstRequest)).thenReturn(List.of(firstEvent));
        when(strategy.retrieveCalendarEvents(integrationInfoDto, secondRequest)).thenReturn(List.of(secondEvent));

        List<CalendarEventDto> result = calendarExternalEventRetrieveService.retrieveExternalCalendarTasks(ACCOUNT_ID, filterVo);

        assertThat(result).extracting(CalendarEventDto::getTitle).containsExactly("first", "second");
    }

    private CalendarEventSearchFilterVo buildFilter(List<String> calendarIds) {
        CalendarEventSearchFilterVo filterVo = new CalendarEventSearchFilterVo();
        filterVo.setWorkspaceId(WORKSPACE_ID);
        filterVo.setCalendarIdList(calendarIds);
        return filterVo;
    }

    private ExternalCalendarSourceDto buildSource(String sourceId) {
        ExternalCalendarSourceDto sourceDto = new ExternalCalendarSourceDto();
        sourceDto.setExternalCalendarSourceId(sourceId);
        return sourceDto;
    }

    private CalendarDto buildCalendar(List<ExternalCalendarSourceDto> sources) {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        integrationInfoDto.setProvider(IntegrationProvider.GOOGLE);
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setCalendarId(CALENDAR_ID);
        calendarDto.setIntegrationInfo(integrationInfoDto);
        calendarDto.setCalendarSources(sources);
        return calendarDto;
    }

    private CalendarMemberDto buildMember(CalendarDto calendarDto) {
        CalendarMemberDto memberDto = new CalendarMemberDto();
        memberDto.setCalendar(calendarDto);
        return memberDto;
    }
}
