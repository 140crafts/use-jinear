package co.jinear.core.repository.calendar;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.calendar.Calendar;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/calendar_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/calendar_repository_revert.sql")
class CalendarRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-cal-workspace";
    private static final String ACCOUNT_ID = "jpa-cal-account-one";
    private static final String INTEGRATION_INFO_ID = "jpa-cal-integration";

    @Autowired
    private CalendarRepository calendarRepository;

    @Test
    void should_find_active_calendar_by_id() {
        Optional<Calendar> result = calendarRepository.findByCalendarIdAndPassiveIdIsNull("jpa-cal-first");

        assertThat(result).get().extracting(Calendar::getName).isEqualTo("First");
    }

    @Test
    void should_not_find_deleted_calendar_by_id() {
        Optional<Calendar> result = calendarRepository.findByCalendarIdAndPassiveIdIsNull("jpa-cal-deleted");

        assertThat(result).isEmpty();
    }

    @Test
    void should_count_active_calendars_of_workspace_initializer_and_integration() {
        Long result = calendarRepository.countAllByWorkspaceIdAndInitializedByAndIntegrationInfoIdAndPassiveIdIsNull(WORKSPACE_ID, ACCOUNT_ID, INTEGRATION_INFO_ID);

        assertThat(result).isEqualTo(2L);
    }

    @Test
    void should_count_zero_when_no_calendar_matches_the_integration() {
        Long result = calendarRepository.countAllByWorkspaceIdAndInitializedByAndIntegrationInfoIdAndPassiveIdIsNull(WORKSPACE_ID, ACCOUNT_ID, "jpa-cal-integration-unknown");

        assertThat(result).isZero();
    }

    @Test
    void should_count_calendars_of_one_workspace_only() {
        Long result = calendarRepository.countAllByWorkspaceIdAndInitializedByAndIntegrationInfoIdAndPassiveIdIsNull("jpa-cal-workspace-two", ACCOUNT_ID, INTEGRATION_INFO_ID);

        assertThat(result).isEqualTo(1L);
    }
}
