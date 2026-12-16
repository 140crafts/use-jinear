package co.jinear.core.repository.calendar;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.calendar.CalendarShareKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/calendar_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/calendar_repository_revert.sql")
class CalendarShareKeyRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-cal-workspace";

    @Autowired
    private CalendarShareKeyRepository calendarShareKeyRepository;

    @Test
    void should_find_active_share_key_by_its_shareable_key() {
        Optional<CalendarShareKey> result = calendarShareKeyRepository.findByShareableKeyAndPassiveIdIsNull("jpa-cal-key-one");

        assertThat(result).get().extracting(CalendarShareKey::getCalendarShareKeyId).isEqualTo("jpa-cal-share-key-one");
    }

    @Test
    void should_not_find_revoked_share_key_by_its_shareable_key() {
        Optional<CalendarShareKey> result = calendarShareKeyRepository.findByShareableKeyAndPassiveIdIsNull("jpa-cal-key-revoked");

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_active_share_key_of_account_in_workspace() {
        Optional<CalendarShareKey> result = calendarShareKeyRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull("jpa-cal-account-two", WORKSPACE_ID);

        assertThat(result).get().extracting(CalendarShareKey::getShareableKey).isEqualTo("jpa-cal-key-two");
    }

    @Test
    void should_not_find_revoked_share_key_of_account_in_workspace() {
        Optional<CalendarShareKey> result = calendarShareKeyRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull("jpa-cal-account-one", "jpa-cal-workspace-two");

        assertThat(result).isEmpty();
    }
}
