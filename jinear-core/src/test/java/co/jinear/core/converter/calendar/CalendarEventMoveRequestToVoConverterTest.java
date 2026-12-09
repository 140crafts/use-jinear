package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.calendar.CalendarEventMoveRequest;
import co.jinear.core.model.vo.calendar.MoveExternalEventVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class CalendarEventMoveRequestToVoConverterTest extends BaseTest {

    private final CalendarEventMoveRequestToVoConverter converter = Mappers.getMapper(CalendarEventMoveRequestToVoConverter.class);

    @Test
    void should_map() {
        CalendarEventMoveRequest request = new CalendarEventMoveRequest();
        request.setCalendarId("calendar-1");
        request.setCalendarSourceId("source-1");
        request.setTargetCalendarSourceId("source-2");
        request.setEventId("event-1");

        MoveExternalEventVo result = converter.convert(request);

        assertThat(result.getCalendarSourceId()).isEqualTo("source-1");
        assertThat(result.getTargetCalendarSourceId()).isEqualTo("source-2");
        assertThat(result.getEventId()).isEqualTo("event-1");
    }
}
