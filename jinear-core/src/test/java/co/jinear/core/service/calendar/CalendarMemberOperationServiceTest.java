package co.jinear.core.service.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.calendar.CalendarMember;
import co.jinear.core.model.vo.calendar.AddCalendarMemberVo;
import co.jinear.core.repository.calendar.CalendarMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CalendarMemberOperationServiceTest extends BaseTest {

    private static final String CALENDAR_ID = "calendar-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private CalendarMemberRepository calendarMemberRepository;
    @Mock
    private CalendarMemberRetrieveService calendarMemberRetrieveService;

    private CalendarMemberOperationService calendarMemberOperationService;

    @BeforeEach
    void setUp() {
        calendarMemberOperationService = new CalendarMemberOperationService(
                calendarMemberRepository,
                calendarMemberRetrieveService
        );
    }

    @Test
    void should_save_calendar_member_with_the_fields_of_the_vo() {
        AddCalendarMemberVo vo = new AddCalendarMemberVo();
        vo.setAccountId(ACCOUNT_ID);
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setCalendarId(CALENDAR_ID);

        calendarMemberOperationService.addCalendarMember(vo);

        ArgumentCaptor<CalendarMember> captor = ArgumentCaptor.forClass(CalendarMember.class);
        verify(calendarMemberRepository).save(captor.capture());
        assertThat(captor.getValue().getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(captor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(captor.getValue().getCalendarId()).isEqualTo(CALENDAR_ID);
    }

    @Test
    void should_set_passive_id_on_removed_member() {
        CalendarMember calendarMember = new CalendarMember();
        when(calendarMemberRetrieveService.retrieveEntity(ACCOUNT_ID, CALENDAR_ID)).thenReturn(calendarMember);

        calendarMemberOperationService.removeCalendarMember(CALENDAR_ID, ACCOUNT_ID, PASSIVE_ID);

        assertThat(calendarMember.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(calendarMemberRepository).save(calendarMember);
    }

    @Test
    void should_not_save_when_member_to_remove_is_not_found() {
        when(calendarMemberRetrieveService.retrieveEntity(ACCOUNT_ID, CALENDAR_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> calendarMemberOperationService.removeCalendarMember(CALENDAR_ID, ACCOUNT_ID, PASSIVE_ID))
                .isInstanceOf(NotFoundException.class);

        verify(calendarMemberRepository, never()).save(any(CalendarMember.class));
    }

    @Test
    void should_remove_every_member_of_the_calendar() {
        calendarMemberOperationService.removeAllMembers(CALENDAR_ID, PASSIVE_ID);

        verify(calendarMemberRepository).removeAllMembers(CALENDAR_ID, PASSIVE_ID);
    }
}
