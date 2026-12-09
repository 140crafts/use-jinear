package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.calendar.CalendarEventInitializeRequest;
import co.jinear.core.model.vo.calendar.InitializeExternalEventVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CalendarEventInitializeRequestToVoConverterTest extends BaseTest {

    private final CalendarEventInitializeRequestToVoConverter converter = Mappers.getMapper(CalendarEventInitializeRequestToVoConverter.class);

    @Test
    void should_map() {
        ZonedDateTime assignedDate = ZonedDateTime.parse("2026-03-01T10:00:00Z");
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-03-01T11:00:00Z");
        CalendarEventInitializeRequest request = new CalendarEventInitializeRequest();
        request.setCalendarId("calendar-1");
        request.setCalendarSourceId("source-1");
        request.setSummary("Planning");
        request.setDescription("Quarter planning");
        request.setLocation("Room 1");
        request.setAssignedDate(assignedDate);
        request.setDueDate(dueDate);
        request.setHasPreciseAssignedDate(Boolean.TRUE);
        request.setHasPreciseDueDate(Boolean.TRUE);

        InitializeExternalEventVo result = converter.convert(request);

        assertThat(result.getCalendarId()).isEqualTo("calendar-1");
        assertThat(result.getCalendarSourceId()).isEqualTo("source-1");
        assertThat(result.getSummary()).isEqualTo("Planning");
        assertThat(result.getDescription()).isEqualTo("Quarter planning");
        assertThat(result.getLocation()).isEqualTo("Room 1");
        assertThat(result.getAssignedDate()).isEqualTo(assignedDate);
        assertThat(result.getDueDate()).isEqualTo(dueDate);
        assertThat(result.getHasPreciseAssignedDate()).isTrue();
        assertThat(result.getHasPreciseDueDate()).isTrue();
    }
}
