package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.calendar.CalendarEventDateUpdateRequest;
import co.jinear.core.model.vo.calendar.UpdateExternalEventDatesVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateExternalEventDatesRequestToVoConverterTest extends BaseTest {

    private final UpdateExternalEventDatesRequestToVoConverter converter = Mappers.getMapper(UpdateExternalEventDatesRequestToVoConverter.class);

    @Test
    void should_map() {
        ZonedDateTime assignedDate = ZonedDateTime.parse("2026-03-01T10:00:00Z");
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-03-01T11:00:00Z");
        CalendarEventDateUpdateRequest request = new CalendarEventDateUpdateRequest();
        request.setCalendarId("calendar-1");
        request.setCalendarSourceId("source-1");
        request.setCalendarEventId("event-1");
        request.setAssignedDate(assignedDate);
        request.setDueDate(dueDate);
        request.setHasPreciseAssignedDate(Boolean.TRUE);
        request.setHasPreciseDueDate(Boolean.FALSE);

        UpdateExternalEventDatesVo result = converter.convert(request);

        assertThat(result.getCalendarId()).isEqualTo("calendar-1");
        assertThat(result.getCalendarSourceId()).isEqualTo("source-1");
        assertThat(result.getCalendarEventId()).isEqualTo("event-1");
        assertThat(result.getAssignedDate()).isEqualTo(assignedDate);
        assertThat(result.getDueDate()).isEqualTo(dueDate);
        assertThat(result.getHasPreciseAssignedDate()).isTrue();
        assertThat(result.getHasPreciseDueDate()).isFalse();
    }
}
