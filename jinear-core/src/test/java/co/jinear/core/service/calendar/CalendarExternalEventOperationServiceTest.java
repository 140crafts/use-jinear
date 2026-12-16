package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.vo.calendar.InitializeExternalEventVo;
import co.jinear.core.model.vo.calendar.MoveExternalEventVo;
import co.jinear.core.model.vo.calendar.UpdateExternalEventDatesVo;
import co.jinear.core.model.vo.calendar.UpdateExternalEventTitleDescriptionVo;
import co.jinear.core.service.integration.calendar.IntegrationCalendarRetrieveStrategy;
import co.jinear.core.service.integration.calendar.IntegrationCalendarRetrieveStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CalendarExternalEventOperationServiceTest extends BaseTest {

    private static final String SOURCE_ID = "source-1";
    private static final String EVENT_ID = "event-1";

    @Mock
    private IntegrationCalendarRetrieveStrategyFactory integrationCalendarRetrieveStrategyFactory;
    @Mock
    private IntegrationCalendarRetrieveStrategy strategy;

    private CalendarExternalEventOperationService calendarExternalEventOperationService;

    private IntegrationInfoDto integrationInfoDto;

    @BeforeEach
    void setUp() {
        calendarExternalEventOperationService = new CalendarExternalEventOperationService(integrationCalendarRetrieveStrategyFactory);
        integrationInfoDto = new IntegrationInfoDto();
        integrationInfoDto.setProvider(IntegrationProvider.GOOGLE);
    }

    @Test
    void should_insert_event_through_the_strategy_of_the_provider() {
        InitializeExternalEventVo vo = new InitializeExternalEventVo();
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);

        calendarExternalEventOperationService.insertCalendarEvent(integrationInfoDto, vo);

        verify(strategy).insertCalendarEvent(integrationInfoDto, vo);
    }

    @Test
    void should_move_event_through_the_strategy_of_the_provider() {
        MoveExternalEventVo vo = new MoveExternalEventVo();
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);

        calendarExternalEventOperationService.moveCalendarEvent(integrationInfoDto, vo);

        verify(strategy).moveCalendarEvent(integrationInfoDto, vo);
    }

    @Test
    void should_update_event_dates_through_the_strategy_of_the_provider() {
        UpdateExternalEventDatesVo vo = new UpdateExternalEventDatesVo();
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);

        calendarExternalEventOperationService.updateCalendarEventDates(integrationInfoDto, vo);

        verify(strategy).updateCalendarEventDates(integrationInfoDto, vo);
    }

    @Test
    void should_update_event_title_and_description_through_the_strategy_of_the_provider() {
        UpdateExternalEventTitleDescriptionVo vo = new UpdateExternalEventTitleDescriptionVo();
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);

        calendarExternalEventOperationService.updateCalendarEventTitleDescription(integrationInfoDto, vo);

        verify(strategy).updateCalendarEventTitleDescription(integrationInfoDto, vo);
    }

    @Test
    void should_delete_event_through_the_strategy_of_the_provider() {
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(strategy);

        calendarExternalEventOperationService.deleteCalendarEvent(integrationInfoDto, SOURCE_ID, EVENT_ID);

        verify(strategy).deleteCalendarEvent(integrationInfoDto, SOURCE_ID, EVENT_ID);
    }

    @Test
    void should_throw_exception_when_provider_has_no_strategy() {
        when(integrationCalendarRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenThrow(new BusinessException());

        assertThatThrownBy(() -> calendarExternalEventOperationService.deleteCalendarEvent(integrationInfoDto, SOURCE_ID, EVENT_ID))
                .isInstanceOf(BusinessException.class);
    }
}
