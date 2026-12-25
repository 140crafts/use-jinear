package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.integration.IntegrationInfoDtoConverter;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.entity.calendar.Calendar;
import co.jinear.core.model.entity.integration.IntegrationInfo;
import co.jinear.core.model.entity.integration.IntegrationScope;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.enumtype.integration.IntegrationScopeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CalendarDtoConverterTest extends BaseTest {

    private static final String CALENDAR_ID = "calendar-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String INITIALIZED_BY = "account-1";
    private static final String INTEGRATION_INFO_ID = "integration-info-1";
    private static final String CALENDAR_NAME = "Project calendar";

    @Mock
    private IntegrationInfoDtoConverter integrationInfoDtoConverter;

    private CalendarDtoConverter calendarDtoConverter;

    @BeforeEach
    void setUp() {
        calendarDtoConverter = new CalendarDtoConverterImpl(integrationInfoDtoConverter);
    }

    @Test
    void should_map_calendar_with_provider_and_scopes_of_integration_info() {
        IntegrationInfo integrationInfo = integrationInfo(IntegrationScopeType.LOGIN, IntegrationScopeType.CALENDAR);
        Calendar calendar = calendar(integrationInfo);
        IntegrationInfoDto integrationInfoDto = new IntegrationInfoDto();
        when(integrationInfoDtoConverter.map(integrationInfo)).thenReturn(integrationInfoDto);

        CalendarDto result = calendarDtoConverter.convert(calendar);

        assertThat(result.getCalendarId()).isEqualTo(CALENDAR_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getInitializedBy()).isEqualTo(INITIALIZED_BY);
        assertThat(result.getIntegrationInfoId()).isEqualTo(INTEGRATION_INFO_ID);
        assertThat(result.getName()).isEqualTo(CALENDAR_NAME);
        assertThat(result.getIntegrationInfo()).isSameAs(integrationInfoDto);
        assertThat(result.getProvider()).isEqualTo(IntegrationProvider.GOOGLE);
        assertThat(result.getScopes()).containsExactlyInAnyOrder(IntegrationScopeType.LOGIN, IntegrationScopeType.CALENDAR);
    }

    @Test
    void should_map_calendar_without_provider_and_scopes_when_it_has_no_integration_info() {
        Calendar calendar = calendar(null);

        CalendarDto result = calendarDtoConverter.convert(calendar);

        assertThat(result.getCalendarId()).isEqualTo(CALENDAR_ID);
        assertThat(result.getIntegrationInfo()).isNull();
        assertThat(result.getProvider()).isNull();
        assertThat(result.getScopes()).isNull();
    }

    @Test
    void should_map_calendar_without_scopes_when_integration_info_has_no_scopes() {
        IntegrationInfo integrationInfo = new IntegrationInfo();
        integrationInfo.setProvider(IntegrationProvider.GOOGLE);
        Calendar calendar = calendar(integrationInfo);

        CalendarDto result = calendarDtoConverter.convert(calendar);

        assertThat(result.getProvider()).isEqualTo(IntegrationProvider.GOOGLE);
        assertThat(result.getScopes()).isNull();
    }

    @Test
    void should_map_null_calendar_to_null() {
        CalendarDto result = calendarDtoConverter.convert(null);

        assertThat(result).isNull();
    }

    private Calendar calendar(IntegrationInfo integrationInfo) {
        Calendar calendar = new Calendar();
        calendar.setCalendarId(CALENDAR_ID);
        calendar.setWorkspaceId(WORKSPACE_ID);
        calendar.setInitializedBy(INITIALIZED_BY);
        calendar.setIntegrationInfoId(INTEGRATION_INFO_ID);
        calendar.setName(CALENDAR_NAME);
        calendar.setIntegrationInfo(integrationInfo);
        return calendar;
    }

    private IntegrationInfo integrationInfo(IntegrationScopeType... scopeTypes) {
        IntegrationInfo integrationInfo = new IntegrationInfo();
        integrationInfo.setProvider(IntegrationProvider.GOOGLE);
        Set<IntegrationScope> scopes = new HashSet<>();
        for (IntegrationScopeType scopeType : scopeTypes) {
            IntegrationScope integrationScope = new IntegrationScope();
            integrationScope.setScope(scopeType);
            scopes.add(integrationScope);
        }
        integrationInfo.setScopes(scopes);
        return integrationInfo;
    }
}
