package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.CalendarShareKeyDto;
import co.jinear.core.model.entity.calendar.CalendarShareKey;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class CalendarShareKeyDtoConverterTest extends BaseTest {

    private final CalendarShareKeyDtoConverter converter = Mappers.getMapper(CalendarShareKeyDtoConverter.class);

    @Test
    void should_map() {
        CalendarShareKey calendarShareKey = new CalendarShareKey();
        calendarShareKey.setCalendarShareKeyId("share-key-1");
        calendarShareKey.setAccountId("account-1");
        calendarShareKey.setWorkspaceId("workspace-1");
        calendarShareKey.setShareableKey("key-1");

        CalendarShareKeyDto result = converter.convert(calendarShareKey);

        assertThat(result.getCalendarShareKeyId()).isEqualTo("share-key-1");
        assertThat(result.getAccountId()).isEqualTo("account-1");
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getShareableKey()).isEqualTo("key-1");
    }
}
