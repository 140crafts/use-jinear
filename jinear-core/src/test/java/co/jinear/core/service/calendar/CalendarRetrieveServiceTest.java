package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.calendar.CalendarDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.entity.calendar.Calendar;
import co.jinear.core.repository.calendar.CalendarRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class CalendarRetrieveServiceTest extends BaseTest {

    private static final String CALENDAR_ID = "calendar-1";

    @Mock
    private CalendarRepository calendarRepository;
    @Mock
    private CalendarDtoConverter calendarDtoConverter;

    private CalendarRetrieveService calendarRetrieveService;

    @BeforeEach
    void setUp() {
        calendarRetrieveService = new CalendarRetrieveService(calendarRepository, calendarDtoConverter);
    }

    @Test
    void should_retrieve_calendar_entity() {
        Calendar calendar = new Calendar();
        when(calendarRepository.findByCalendarIdAndPassiveIdIsNull(CALENDAR_ID)).thenReturn(Optional.of(calendar));

        Calendar result = calendarRetrieveService.retrieveEntity(CALENDAR_ID);

        assertThat(result).isSameAs(calendar);
    }

    @Test
    void should_throw_exception_when_calendar_entity_is_not_found() {
        when(calendarRepository.findByCalendarIdAndPassiveIdIsNull(CALENDAR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> calendarRetrieveService.retrieveEntity(CALENDAR_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_calendar_dto() {
        Calendar calendar = new Calendar();
        CalendarDto calendarDto = new CalendarDto();
        when(calendarRepository.findByCalendarIdAndPassiveIdIsNull(CALENDAR_ID)).thenReturn(Optional.of(calendar));
        when(calendarDtoConverter.convert(calendar)).thenReturn(calendarDto);

        CalendarDto result = calendarRetrieveService.retrieveCalendar(CALENDAR_ID);

        assertThat(result).isSameAs(calendarDto);
    }

    @Test
    void should_throw_exception_when_calendar_is_not_found() {
        when(calendarRepository.findByCalendarIdAndPassiveIdIsNull(CALENDAR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> calendarRetrieveService.retrieveCalendar(CALENDAR_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_report_calendar_exists_when_count_is_positive() {
        when(calendarRepository.countAllByWorkspaceIdAndInitializedByAndIntegrationInfoIdAndPassiveIdIsNull("ws", "acc", "int")).thenReturn(1L);

        Boolean result = calendarRetrieveService.checkCalendarExist("ws", "acc", "int");

        assertThat(result).isTrue();
    }

    @Test
    void should_report_calendar_does_not_exist_when_count_is_zero() {
        when(calendarRepository.countAllByWorkspaceIdAndInitializedByAndIntegrationInfoIdAndPassiveIdIsNull("ws", "acc", "int")).thenReturn(0L);

        Boolean result = calendarRetrieveService.checkCalendarExist("ws", "acc", "int");

        assertThat(result).isFalse();
    }
}
