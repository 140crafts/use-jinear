package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.calendar.CalendarEventTitleDescriptionUpdateRequest;
import co.jinear.core.model.vo.calendar.UpdateExternalEventTitleDescriptionVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateExternalEventTitleDescriptionToVoConverterTest extends BaseTest {

    private final UpdateExternalEventTitleDescriptionToVoConverter converter = Mappers.getMapper(UpdateExternalEventTitleDescriptionToVoConverter.class);

    @Test
    void should_map() {
        CalendarEventTitleDescriptionUpdateRequest request = new CalendarEventTitleDescriptionUpdateRequest();
        request.setCalendarId("calendar-1");
        request.setCalendarSourceId("source-1");
        request.setCalendarEventId("event-1");
        request.setTitle("New title");
        request.setDescription("New description");

        UpdateExternalEventTitleDescriptionVo result = converter.converter(request);

        assertThat(result.getCalendarId()).isEqualTo("calendar-1");
        assertThat(result.getCalendarSourceId()).isEqualTo("source-1");
        assertThat(result.getCalendarEventId()).isEqualTo("event-1");
        assertThat(result.getTitle()).isEqualTo("New title");
        assertThat(result.getDescription()).isEqualTo("New description");
    }
}
