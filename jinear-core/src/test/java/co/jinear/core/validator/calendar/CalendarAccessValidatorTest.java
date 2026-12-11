package co.jinear.core.validator.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.service.calendar.CalendarMemberRetrieveService;
import co.jinear.core.service.calendar.CalendarRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class CalendarAccessValidatorTest extends BaseTest {

    private static final String CALENDAR_ID = "calendar-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String OWNER_ACCOUNT_ID = "owner";
    private static final String OTHER_ACCOUNT_ID = "other";

    @Mock
    private CalendarMemberRetrieveService calendarMemberRetrieveService;
    @Mock
    private CalendarRetrieveService calendarRetrieveService;

    private CalendarAccessValidator calendarAccessValidator;

    @BeforeEach
    void setUp() {
        calendarAccessValidator = new CalendarAccessValidator(
                calendarMemberRetrieveService,
                calendarRetrieveService
        );
    }

    @Test
    void should_accept_calendar_access_of_a_calendar_member() {
        when(calendarMemberRetrieveService.isCalendarMember(OTHER_ACCOUNT_ID, CALENDAR_ID)).thenReturn(true);

        assertThatCode(() -> calendarAccessValidator.validateHasCalendarAccess(OTHER_ACCOUNT_ID, CALENDAR_ID))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_account_is_not_a_calendar_member() {
        when(calendarMemberRetrieveService.isCalendarMember(OTHER_ACCOUNT_ID, CALENDAR_ID)).thenReturn(false);

        assertThatThrownBy(() -> calendarAccessValidator.validateHasCalendarAccess(OTHER_ACCOUNT_ID, CALENDAR_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_accept_the_calendar_owner() {
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenReturn(buildCalendar());

        assertThatCode(() -> calendarAccessValidator.validateIsCalendarOwner(OWNER_ACCOUNT_ID, CALENDAR_ID))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_account_is_not_the_calendar_owner() {
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenReturn(buildCalendar());

        assertThatThrownBy(() -> calendarAccessValidator.validateIsCalendarOwner(OTHER_ACCOUNT_ID, CALENDAR_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_on_owner_check_when_calendar_is_not_found() {
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> calendarAccessValidator.validateIsCalendarOwner(OWNER_ACCOUNT_ID, CALENDAR_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_report_calendar_owner_by_initializer_account() {
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenReturn(buildCalendar());

        boolean ownerResult = calendarAccessValidator.isCalendarOwner(OWNER_ACCOUNT_ID, CALENDAR_ID);
        boolean otherResult = calendarAccessValidator.isCalendarOwner(OTHER_ACCOUNT_ID, CALENDAR_ID);

        assertThat(ownerResult).isTrue();
        assertThat(otherResult).isFalse();
    }

    private CalendarDto buildCalendar() {
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setCalendarId(CALENDAR_ID);
        calendarDto.setWorkspaceId(WORKSPACE_ID);
        calendarDto.setInitializedBy(OWNER_ACCOUNT_ID);
        return calendarDto;
    }
}
