package co.jinear.core.repository.calendar;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.calendar.CalendarMember;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/calendar_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/calendar_repository_revert.sql")
class CalendarMemberRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-cal-workspace";
    private static final String ACCOUNT_ONE_ID = "jpa-cal-account-one";
    private static final String ACCOUNT_TWO_ID = "jpa-cal-account-two";
    private static final String FIRST_CALENDAR_ID = "jpa-cal-first";
    private static final String SECOND_CALENDAR_ID = "jpa-cal-second";
    private static final String NEW_PASSIVE_ID = "jpa-cal-new-passive";

    @Autowired
    private CalendarMemberRepository calendarMemberRepository;

    @Test
    void should_find_active_membership_of_account_in_calendar() {
        Optional<CalendarMember> result = calendarMemberRepository.findFirstByAccountIdAndCalendarIdAndPassiveIdIsNull(ACCOUNT_ONE_ID, FIRST_CALENDAR_ID);

        assertThat(result).get().extracting(CalendarMember::getCalendarMemberId).isEqualTo("jpa-cal-member-one-first");
    }

    @Test
    void should_not_find_removed_membership_of_account_in_calendar() {
        Optional<CalendarMember> result = calendarMemberRepository.findFirstByAccountIdAndCalendarIdAndPassiveIdIsNull(ACCOUNT_ONE_ID, "jpa-cal-other-integration");

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_active_memberships_of_account_in_workspace() {
        List<CalendarMember> result = calendarMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ONE_ID, WORKSPACE_ID);

        assertThat(result).extracting(CalendarMember::getCalendarMemberId).containsExactlyInAnyOrder("jpa-cal-member-one-first", "jpa-cal-member-one-second");
    }

    @Test
    void should_find_active_memberships_of_account_among_the_given_calendars() {
        List<CalendarMember> result = calendarMemberRepository.findAllByAccountIdAndWorkspaceIdAndCalendarIdIsInAndPassiveIdIsNull(ACCOUNT_ONE_ID, WORKSPACE_ID, List.of(SECOND_CALENDAR_ID, "jpa-cal-other-integration", "jpa-cal-other-workspace"));

        assertThat(result).extracting(CalendarMember::getCalendarMemberId).containsExactly("jpa-cal-member-one-second");
    }

    @Test
    void should_find_active_members_of_calendar_paged() {
        Page<CalendarMember> result = calendarMemberRepository.findAllByCalendarIdAndPassiveIdIsNull(FIRST_CALENDAR_ID, PageRequest.of(0, 1));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_find_all_active_members_of_calendar_without_removed_ones() {
        Page<CalendarMember> result = calendarMemberRepository.findAllByCalendarIdAndPassiveIdIsNull(FIRST_CALENDAR_ID, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(CalendarMember::getCalendarMemberId).containsExactlyInAnyOrder("jpa-cal-member-one-first", "jpa-cal-member-two-first");
    }

    @Test
    void should_remove_every_active_member_of_calendar_only() {
        calendarMemberRepository.removeAllMembers(FIRST_CALENDAR_ID, NEW_PASSIVE_ID);

        CalendarMember memberOne = testEntityManager.find(CalendarMember.class, "jpa-cal-member-one-first");
        CalendarMember memberTwo = testEntityManager.find(CalendarMember.class, "jpa-cal-member-two-first");
        CalendarMember alreadyRemoved = testEntityManager.find(CalendarMember.class, "jpa-cal-member-two-first-removed");
        CalendarMember otherCalendar = testEntityManager.find(CalendarMember.class, "jpa-cal-member-one-second");
        assertThat(memberOne.getPassiveId()).isEqualTo(NEW_PASSIVE_ID);
        assertThat(memberTwo.getPassiveId()).isEqualTo(NEW_PASSIVE_ID);
        assertThat(alreadyRemoved.getPassiveId()).isEqualTo("jpa-cal-old-passive");
        assertThat(otherCalendar.getPassiveId()).isNull();
    }

    @Test
    void should_not_find_members_of_removed_calendar_after_removal() {
        calendarMemberRepository.removeAllMembers(FIRST_CALENDAR_ID, NEW_PASSIVE_ID);

        Optional<CalendarMember> result = calendarMemberRepository.findFirstByAccountIdAndCalendarIdAndPassiveIdIsNull(ACCOUNT_TWO_ID, FIRST_CALENDAR_ID);

        assertThat(result).isEmpty();
    }
}
