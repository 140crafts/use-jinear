package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.calendar.CalendarMemberDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.dto.calendar.CalendarMemberDto;
import co.jinear.core.model.entity.calendar.CalendarMember;
import co.jinear.core.repository.calendar.CalendarMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class CalendarMemberRetrieveServiceTest extends BaseTest {

    private static final String CALENDAR_ID = "calendar-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private CalendarMemberRepository calendarMemberRepository;
    @Mock
    private CalendarMemberDtoConverter calendarMemberDtoConverter;
    @Mock
    private CalendarExternalSourceRetrieveService calendarExternalSourceRetrieveService;

    private CalendarMemberRetrieveService calendarMemberRetrieveService;

    @BeforeEach
    void setUp() {
        calendarMemberRetrieveService = new CalendarMemberRetrieveService(
                calendarMemberRepository,
                calendarMemberDtoConverter,
                calendarExternalSourceRetrieveService
        );
    }

    @Test
    void should_retrieve_active_member_entity() {
        CalendarMember calendarMember = new CalendarMember();
        when(calendarMemberRepository.findFirstByAccountIdAndCalendarIdAndPassiveIdIsNull(ACCOUNT_ID, CALENDAR_ID)).thenReturn(Optional.of(calendarMember));

        CalendarMember result = calendarMemberRetrieveService.retrieveEntity(ACCOUNT_ID, CALENDAR_ID);

        assertThat(result).isSameAs(calendarMember);
    }

    @Test
    void should_throw_exception_when_member_entity_is_not_found() {
        when(calendarMemberRepository.findFirstByAccountIdAndCalendarIdAndPassiveIdIsNull(ACCOUNT_ID, CALENDAR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> calendarMemberRetrieveService.retrieveEntity(ACCOUNT_ID, CALENDAR_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_account_calendars_with_external_sources() {
        CalendarMember calendarMember = new CalendarMember();
        CalendarDto calendarDto = new CalendarDto();
        CalendarDto calendarWithSources = new CalendarDto();
        CalendarMemberDto memberDto = new CalendarMemberDto();
        memberDto.setCalendar(calendarDto);
        when(calendarMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(calendarMember));
        when(calendarMemberDtoConverter.convert(calendarMember)).thenReturn(memberDto);
        when(calendarExternalSourceRetrieveService.retrieveAndSetExternalCalendarSources(calendarDto)).thenReturn(calendarWithSources);

        List<CalendarMemberDto> result = calendarMemberRetrieveService.retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(memberDto);
        assertThat(result.getFirst().getCalendar()).isSameAs(calendarWithSources);
    }

    @Test
    void should_retrieve_requested_calendars_with_external_sources() {
        CalendarMember calendarMember = new CalendarMember();
        CalendarDto calendarDto = new CalendarDto();
        CalendarMemberDto memberDto = new CalendarMemberDto();
        memberDto.setCalendar(calendarDto);
        when(calendarMemberRepository.findAllByAccountIdAndWorkspaceIdAndCalendarIdIsInAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, List.of(CALENDAR_ID))).thenReturn(List.of(calendarMember));
        when(calendarMemberDtoConverter.convert(calendarMember)).thenReturn(memberDto);
        when(calendarExternalSourceRetrieveService.retrieveAndSetExternalCalendarSources(calendarDto)).thenReturn(calendarDto);

        List<CalendarMemberDto> result = calendarMemberRetrieveService.retrieveCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID, List.of(CALENDAR_ID));

        assertThat(result).containsExactly(memberDto);
    }

    @Test
    void should_retrieve_calendar_members_page_of_fifty() {
        CalendarMember calendarMember = new CalendarMember();
        CalendarMemberDto memberDto = new CalendarMemberDto();
        Page<CalendarMember> entityPage = new PageImpl<>(List.of(calendarMember));
        when(calendarMemberRepository.findAllByCalendarIdAndPassiveIdIsNull(CALENDAR_ID, PageRequest.of(2, 50))).thenReturn(entityPage);
        when(calendarMemberDtoConverter.convert(calendarMember)).thenReturn(memberDto);

        Page<CalendarMemberDto> result = calendarMemberRetrieveService.findAllByCalendarIdAndPassiveIdIsNull(CALENDAR_ID, 2);

        assertThat(result.getContent()).containsExactly(memberDto);
    }

    @Test
    void should_report_calendar_membership_when_active_member_exists() {
        when(calendarMemberRepository.findFirstByAccountIdAndCalendarIdAndPassiveIdIsNull(ACCOUNT_ID, CALENDAR_ID)).thenReturn(Optional.of(new CalendarMember()));

        boolean result = calendarMemberRetrieveService.isCalendarMember(ACCOUNT_ID, CALENDAR_ID);

        assertThat(result).isTrue();
    }

    @Test
    void should_report_no_calendar_membership_when_no_active_member_exists() {
        when(calendarMemberRepository.findFirstByAccountIdAndCalendarIdAndPassiveIdIsNull(ACCOUNT_ID, CALENDAR_ID)).thenReturn(Optional.empty());

        boolean result = calendarMemberRetrieveService.isCalendarMember(ACCOUNT_ID, CALENDAR_ID);

        assertThat(result).isFalse();
    }
}
