package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.ExternalCalendarSourceDto;
import co.jinear.core.model.vo.calendar.CalendarEventSearchFilterVo;
import co.jinear.core.system.gcloud.googleapis.model.calendar.request.RetrieveEventListRequest;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class RetrieveEventListRequestConverterTest extends BaseTest {

    private final RetrieveEventListRequestConverter converter = new RetrieveEventListRequestConverter();

    @Test
    void should_map_source_id_and_utc_time_range() {
        CalendarEventSearchFilterVo filterVo = new CalendarEventSearchFilterVo();
        filterVo.setTimespanStart(ZonedDateTime.parse("2026-03-01T10:00:00+03:00"));
        filterVo.setTimespanEnd(ZonedDateTime.parse("2026-03-08T10:00:00+03:00"));
        ExternalCalendarSourceDto sourceDto = new ExternalCalendarSourceDto();
        sourceDto.setExternalCalendarSourceId("source-1");

        RetrieveEventListRequest result = converter.convert(filterVo, sourceDto);

        assertThat(result.getCalendarSourceId()).isEqualTo("source-1");
        assertThat(result.getTimeMin()).isEqualTo("2026-03-01T07:00:00Z");
        assertThat(result.getTimeMax()).isEqualTo("2026-03-08T07:00:00Z");
    }
}
