package co.jinear.core.manager.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.calendar.CalendarMemberOperationService;
import co.jinear.core.service.calendar.CalendarOperationService;
import co.jinear.core.service.calendar.CalendarRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CalendarManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String CALENDAR_ID = "calendar-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private CalendarRetrieveService calendarRetrieveService;
    @Mock
    private CalendarOperationService calendarOperationService;
    @Mock
    private CalendarMemberOperationService calendarMemberOperationService;
    @Mock
    private PassiveService passiveService;

    private CalendarManager calendarManager;

    @BeforeEach
    void setUp() {
        calendarManager = new CalendarManager(
                sessionInfoService,
                workspaceValidator,
                calendarRetrieveService,
                calendarOperationService,
                calendarMemberOperationService,
                passiveService
        );
    }

    @Test
    void should_passivize_calendar_and_members_with_one_passive_owned_by_current_account() {
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenReturn(calendarDto);
        when(calendarOperationService.passivizeCalendar(CALENDAR_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = calendarManager.deleteCalendar(CALENDAR_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, calendarRetrieveService, workspaceValidator, calendarOperationService, calendarMemberOperationService, passiveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(calendarRetrieveService).retrieveCalendar(CALENDAR_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarOperationService).passivizeCalendar(CALENDAR_ID);
        inOrder.verify(calendarMemberOperationService).removeAllMembers(CALENDAR_ID, PASSIVE_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_delete_calendar_when_account_is_not_in_the_calendar_workspace() {
        CalendarDto calendarDto = new CalendarDto();
        calendarDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenReturn(calendarDto);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> calendarManager.deleteCalendar(CALENDAR_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarOperationService, calendarMemberOperationService, passiveService);
    }

    @Test
    void should_not_delete_calendar_when_calendar_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> calendarManager.deleteCalendar(CALENDAR_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceValidator, calendarOperationService, passiveService);
    }
}
