package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.dto.calendar.ExternalCalendarSourceDto;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.service.integration.calendar.IntegrationCalendarRetrieveStrategy;
import co.jinear.core.service.integration.calendar.IntegrationCalendarRetrieveStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CalendarExternalSourceRetrieveServiceTest extends BaseTest {

    @Mock
    private IntegrationCalendarRetrieveStrategyFactory integrationCalendarRetrieveStrategyFactory;
    @Mock
    private IntegrationCalendarRetrieveStrategy strategy;

    private CalendarExternalSourceRetrieveService calendarExternalSourceRetrieveService;

    @BeforeEach
    void setUp() {
        calendarExternalSourceRetrieveService = new CalendarExternalSourceRetrieveService(integrationCalendarRetrieveStrategyFactory);
    }

    @Test
    void should_set_external_sources_on_calendar_with_integration() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        integrationInfoDto.setProvider(IntegrationProvider.GOOGLE);
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setCalendarId("calendar-1");
        calendarDto.setIntegrationInfo(integrationInfoDto);
        ExternalCalendarSourceDto sourceDto = new ExternalCalendarSourceDto();
        sourceDto.setExternalCalendarSourceId("source-1");
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);
        when(strategy.retrieveCalendarSources(integrationInfoDto)).thenReturn(List.of(sourceDto));

        CalendarDto result = calendarExternalSourceRetrieveService.retrieveAndSetExternalCalendarSources(calendarDto);

        assertThat(result).isSameAs(calendarDto);
        assertThat(result.getCalendarSources()).containsExactly(sourceDto);
    }

    @Test
    void should_leave_calendar_without_integration_untouched() {
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setCalendarId("calendar-1");

        CalendarDto result = calendarExternalSourceRetrieveService.retrieveAndSetExternalCalendarSources(calendarDto);

        assertThat(result.getCalendarSources()).isNull();
        verifyNoInteractions(integrationCalendarRetrieveStrategyFactory);
    }

    @Test
    void should_retrieve_integration_calendar_sources_through_the_strategy() {
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        integrationInfoDto.setProvider(IntegrationProvider.GOOGLE);
        ExternalCalendarSourceDto sourceDto = new ExternalCalendarSourceDto();
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);
        when(strategy.retrieveCalendarSources(integrationInfoDto)).thenReturn(List.of(sourceDto));

        List<ExternalCalendarSourceDto> result = calendarExternalSourceRetrieveService.retrieveIntegrationCalendarSources(integrationInfoDto);

        assertThat(result).containsExactly(sourceDto);
    }
}
