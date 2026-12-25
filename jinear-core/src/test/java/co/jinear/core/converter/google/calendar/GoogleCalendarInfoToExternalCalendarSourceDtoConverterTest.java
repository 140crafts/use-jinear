package co.jinear.core.converter.google.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.ExternalCalendarSourceDto;
import co.jinear.core.system.gcloud.googleapis.model.calendar.enumtype.GoogleCalendarAccessRoleType;
import co.jinear.core.system.gcloud.googleapis.model.calendar.vo.GoogleCalendarInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleCalendarInfoToExternalCalendarSourceDtoConverterTest extends BaseTest {

    private final GoogleCalendarInfoToExternalCalendarSourceDtoConverter converter = new GoogleCalendarInfoToExternalCalendarSourceDtoConverterImpl();

    @Test
    void should_map_calendar_info_with_id_as_external_calendar_source_id() {
        GoogleCalendarInfo googleCalendarInfo = new GoogleCalendarInfo();
        googleCalendarInfo.setId("calendar-id@group.calendar.google.com");
        googleCalendarInfo.setSummary("Project holidays");
        googleCalendarInfo.setDescription("Public holidays of the project");
        googleCalendarInfo.setLocation("Istanbul");
        googleCalendarInfo.setTimeZone("Europe/Istanbul");
        googleCalendarInfo.setAccessRole(GoogleCalendarAccessRoleType.owner);

        ExternalCalendarSourceDto result = converter.convert(googleCalendarInfo);

        assertThat(result.getExternalCalendarSourceId()).isEqualTo("calendar-id@group.calendar.google.com");
        assertThat(result.getSummary()).isEqualTo("Project holidays");
        assertThat(result.getDescription()).isEqualTo("Public holidays of the project");
        assertThat(result.getLocation()).isEqualTo("Istanbul");
        assertThat(result.getTimeZone()).isEqualTo("Europe/Istanbul");
        assertThat(result.getReadOnly()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "freeBusyReader,true",
            "reader,true",
            "writer,false",
            "owner,false"
    })
    void should_mark_calendar_read_only_unless_the_role_can_write(GoogleCalendarAccessRoleType accessRole, boolean expectedReadOnly) {
        GoogleCalendarInfo googleCalendarInfo = new GoogleCalendarInfo();
        googleCalendarInfo.setId("calendar-1");
        googleCalendarInfo.setAccessRole(accessRole);

        ExternalCalendarSourceDto result = converter.convert(googleCalendarInfo);

        assertThat(result.getReadOnly()).isEqualTo(expectedReadOnly);
    }

    @Test
    void should_leave_read_only_empty_when_access_role_is_missing() {
        GoogleCalendarInfo googleCalendarInfo = new GoogleCalendarInfo();
        googleCalendarInfo.setId("calendar-1");

        ExternalCalendarSourceDto result = converter.convert(googleCalendarInfo);

        assertThat(result.getReadOnly()).isNull();
    }

    @Test
    void should_map_null_calendar_info_to_null() {
        ExternalCalendarSourceDto result = converter.convert(null);

        assertThat(result).isNull();
    }
}
