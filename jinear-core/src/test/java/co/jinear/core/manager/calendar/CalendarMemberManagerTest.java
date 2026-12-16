package co.jinear.core.manager.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.calendar.AddCalendarMemberVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.dto.calendar.CalendarMemberDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.calendar.CalendarMemberListingResponse;
import co.jinear.core.model.response.calendar.CalendarMemberPaginatedResponse;
import co.jinear.core.model.vo.calendar.AddCalendarMemberVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.calendar.CalendarMemberOperationService;
import co.jinear.core.service.calendar.CalendarMemberRetrieveService;
import co.jinear.core.service.calendar.CalendarRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.calendar.CalendarAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CalendarMemberManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String CALENDAR_ID = "calendar-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private CalendarMemberRetrieveService calendarMemberRetrieveService;
    @Mock
    private CalendarAccessValidator calendarAccessValidator;
    @Mock
    private CalendarRetrieveService calendarRetrieveService;
    @Mock
    private CalendarMemberOperationService calendarMemberOperationService;
    @Mock
    private AddCalendarMemberVoConverter addCalendarMemberVoConverter;
    @Mock
    private PassiveService passiveService;

    private CalendarMemberManager calendarMemberManager;

    @BeforeEach
    void setUp() {
        calendarMemberManager = new CalendarMemberManager(
                workspaceValidator,
                sessionInfoService,
                calendarMemberRetrieveService,
                calendarAccessValidator,
                calendarRetrieveService,
                calendarMemberOperationService,
                addCalendarMemberVoConverter,
                passiveService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_retrieve_member_calendars_after_workspace_access_check() {
        CalendarMemberDto memberDto = new CalendarMemberDto();
        when(calendarMemberRetrieveService.retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(memberDto));

        CalendarMemberListingResponse response = calendarMemberManager.retrieveMemberCalendars(WORKSPACE_ID);

        assertThat(response.getCalendarMemberDtos()).containsExactly(memberDto);
        InOrder inOrder = inOrder(workspaceValidator, calendarMemberRetrieveService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarMemberRetrieveService).retrieveAccountCalendarsIncludingExternalSources(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_not_retrieve_member_calendars_when_account_is_not_in_workspace() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> calendarMemberManager.retrieveMemberCalendars(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarMemberRetrieveService);
    }

    @Test
    void should_retrieve_calendar_members_page_after_calendar_access_check() {
        CalendarMemberDto memberDto = new CalendarMemberDto();
        when(calendarMemberRetrieveService.findAllByCalendarIdAndPassiveIdIsNull(CALENDAR_ID, 1)).thenReturn(new PageImpl<>(List.of(memberDto)));

        CalendarMemberPaginatedResponse response = calendarMemberManager.retrieveCalendarMembers(CALENDAR_ID, 1);

        assertThat(response.getCalendarMemberDtos().getContent()).containsExactly(memberDto);
        InOrder inOrder = inOrder(calendarAccessValidator, calendarMemberRetrieveService);
        inOrder.verify(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(calendarMemberRetrieveService).findAllByCalendarIdAndPassiveIdIsNull(CALENDAR_ID, 1);
    }

    @Test
    void should_not_retrieve_calendar_members_when_account_is_not_a_calendar_member() {
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarMemberManager.retrieveCalendarMembers(CALENDAR_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarMemberRetrieveService);
    }

    @Test
    void should_add_member_after_calendar_owner_check() {
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setWorkspaceId(WORKSPACE_ID);
        AddCalendarMemberVo vo = new AddCalendarMemberVo();
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenReturn(calendarDto);
        when(addCalendarMemberVoConverter.map(calendarDto, OTHER_ACCOUNT_ID)).thenReturn(vo);

        BaseResponse response = calendarMemberManager.addCalendarMember(CALENDAR_ID, OTHER_ACCOUNT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(calendarAccessValidator, calendarRetrieveService, addCalendarMemberVoConverter, calendarMemberOperationService);
        inOrder.verify(calendarAccessValidator).validateIsCalendarOwner(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(calendarRetrieveService).retrieveCalendar(CALENDAR_ID);
        inOrder.verify(addCalendarMemberVoConverter).map(calendarDto, OTHER_ACCOUNT_ID);
        inOrder.verify(calendarMemberOperationService).addCalendarMember(vo);
    }

    @Test
    void should_not_add_member_when_account_is_not_the_calendar_owner() {
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateIsCalendarOwner(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarMemberManager.addCalendarMember(CALENDAR_ID, OTHER_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarRetrieveService, calendarMemberOperationService);
    }

    @Test
    void should_kick_member_with_a_passive_owned_by_the_kicked_account() {
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        BaseResponse response = calendarMemberManager.kickCalendarMember(CALENDAR_ID, OTHER_ACCOUNT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(calendarAccessValidator, passiveService, calendarMemberOperationService);
        inOrder.verify(calendarAccessValidator).validateIsCalendarOwner(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(passiveService).createUserActionPassive();
        inOrder.verify(calendarMemberOperationService).removeCalendarMember(CALENDAR_ID, OTHER_ACCOUNT_ID, PASSIVE_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, OTHER_ACCOUNT_ID);
    }

    @Test
    void should_not_kick_member_when_account_is_not_the_calendar_owner() {
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateIsCalendarOwner(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarMemberManager.kickCalendarMember(CALENDAR_ID, OTHER_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService, calendarMemberOperationService);
    }

    @Test
    void should_not_kick_yourself() {
        assertThatThrownBy(() -> calendarMemberManager.kickCalendarMember(CALENDAR_ID, ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(passiveService, calendarMemberOperationService);
    }

    @Test
    void should_not_kick_yourself_when_account_id_differs_only_by_case() {
        assertThatThrownBy(() -> calendarMemberManager.kickCalendarMember(CALENDAR_ID, ACCOUNT_ID.toUpperCase()))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(passiveService, calendarMemberOperationService);
    }
}
