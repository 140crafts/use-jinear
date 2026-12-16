package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.vo.calendar.AddCalendarMemberVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class AddCalendarMemberVoConverterTest extends BaseTest {

    private final AddCalendarMemberVoConverter converter = Mappers.getMapper(AddCalendarMemberVoConverter.class);

    @Test
    void should_map() {
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setCalendarId("calendar-1");
        calendarDto.setWorkspaceId("workspace-1");

        AddCalendarMemberVo result = converter.map(calendarDto, "account-1");

        assertThat(result.getCalendarId()).isEqualTo("calendar-1");
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getAccountId()).isEqualTo("account-1");
    }
}
