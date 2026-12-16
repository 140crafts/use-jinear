package co.jinear.core.manager.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.calendar.CalendarEventInitializeRequestToVoConverter;
import co.jinear.core.converter.calendar.CalendarEventMoveRequestToVoConverter;
import co.jinear.core.converter.calendar.UpdateExternalEventDatesRequestToVoConverter;
import co.jinear.core.converter.calendar.UpdateExternalEventTitleDescriptionToVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.calendar.CalendarDto;
import co.jinear.core.model.dto.integration.IntegrationInfoDto;
import co.jinear.core.model.request.calendar.CalendarEventDateUpdateRequest;
import co.jinear.core.model.request.calendar.CalendarEventInitializeRequest;
import co.jinear.core.model.request.calendar.CalendarEventMoveRequest;
import co.jinear.core.model.request.calendar.CalendarEventTitleDescriptionUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.vo.calendar.InitializeExternalEventVo;
import co.jinear.core.model.vo.calendar.MoveExternalEventVo;
import co.jinear.core.model.vo.calendar.UpdateExternalEventDatesVo;
import co.jinear.core.model.vo.calendar.UpdateExternalEventTitleDescriptionVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.calendar.CalendarExternalEventOperationService;
import co.jinear.core.service.calendar.CalendarRetrieveService;
import co.jinear.core.validator.calendar.CalendarAccessValidator;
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

class CalendarEventUpdateManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String CALENDAR_ID = "calendar-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String SOURCE_ID = "source-1";
    private static final String EVENT_ID = "event-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private CalendarRetrieveService calendarRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private CalendarExternalEventOperationService calendarExternalEventOperationService;
    @Mock
    private UpdateExternalEventDatesRequestToVoConverter updateExternalEventDatesRequestToVoConverter;
    @Mock
    private UpdateExternalEventTitleDescriptionToVoConverter updateExternalEventTitleDescriptionToVoConverter;
    @Mock
    private CalendarEventInitializeRequestToVoConverter calendarEventInitializeRequestToVoConverter;
    @Mock
    private CalendarEventMoveRequestToVoConverter calendarEventMoveRequestToVoConverter;
    @Mock
    private CalendarAccessValidator calendarAccessValidator;

    private CalendarEventUpdateManager calendarEventUpdateManager;

    private CalendarDto calendarDto;
    private IntegrationInfoDto integrationInfoDto;

    @BeforeEach
    void setUp() {
        calendarEventUpdateManager = new CalendarEventUpdateManager(
                sessionInfoService,
                calendarRetrieveService,
                workspaceValidator,
                calendarExternalEventOperationService,
                updateExternalEventDatesRequestToVoConverter,
                updateExternalEventTitleDescriptionToVoConverter,
                calendarEventInitializeRequestToVoConverter,
                calendarEventMoveRequestToVoConverter,
                calendarAccessValidator
        );
        integrationInfoDto = new IntegrationInfoDto();
        calendarDto = new CalendarDto();
        calendarDto.setCalendarId(CALENDAR_ID);
        calendarDto.setWorkspaceId(WORKSPACE_ID);
        calendarDto.setIntegrationInfo(integrationInfoDto);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenReturn(calendarDto);
    }

    @Test
    void should_insert_event_after_workspace_and_calendar_access_checks() {
        CalendarEventInitializeRequest request = new CalendarEventInitializeRequest();
        request.setCalendarId(CALENDAR_ID);
        InitializeExternalEventVo vo = new InitializeExternalEventVo();
        when(calendarEventInitializeRequestToVoConverter.convert(request)).thenReturn(vo);

        BaseResponse response = calendarEventUpdateManager.insertEvent(request);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, calendarRetrieveService, workspaceValidator, calendarAccessValidator, calendarEventInitializeRequestToVoConverter, calendarExternalEventOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(calendarRetrieveService).retrieveCalendar(CALENDAR_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(calendarEventInitializeRequestToVoConverter).convert(request);
        inOrder.verify(calendarExternalEventOperationService).insertCalendarEvent(integrationInfoDto, vo);
    }

    @Test
    void should_not_insert_event_when_account_is_not_a_calendar_member() {
        CalendarEventInitializeRequest request = new CalendarEventInitializeRequest();
        request.setCalendarId(CALENDAR_ID);
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarEventUpdateManager.insertEvent(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarExternalEventOperationService, calendarEventInitializeRequestToVoConverter);
    }

    @Test
    void should_not_insert_event_when_account_is_not_in_the_calendar_workspace() {
        CalendarEventInitializeRequest request = new CalendarEventInitializeRequest();
        request.setCalendarId(CALENDAR_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> calendarEventUpdateManager.insertEvent(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarAccessValidator, calendarExternalEventOperationService);
    }

    @Test
    void should_move_event_after_workspace_and_calendar_access_checks() {
        CalendarEventMoveRequest request = new CalendarEventMoveRequest();
        request.setCalendarId(CALENDAR_ID);
        MoveExternalEventVo vo = new MoveExternalEventVo();
        when(calendarEventMoveRequestToVoConverter.convert(request)).thenReturn(vo);

        BaseResponse response = calendarEventUpdateManager.moveEvent(request);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(workspaceValidator, calendarAccessValidator, calendarExternalEventOperationService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(calendarExternalEventOperationService).moveCalendarEvent(integrationInfoDto, vo);
    }

    @Test
    void should_not_move_event_when_account_is_not_a_calendar_member() {
        CalendarEventMoveRequest request = new CalendarEventMoveRequest();
        request.setCalendarId(CALENDAR_ID);
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarEventUpdateManager.moveEvent(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarExternalEventOperationService);
    }

    @Test
    void should_update_event_date_after_workspace_and_calendar_access_checks() {
        CalendarEventDateUpdateRequest request = new CalendarEventDateUpdateRequest();
        request.setCalendarId(CALENDAR_ID);
        UpdateExternalEventDatesVo vo = new UpdateExternalEventDatesVo();
        when(updateExternalEventDatesRequestToVoConverter.convert(request)).thenReturn(vo);

        BaseResponse response = calendarEventUpdateManager.updateEventDate(request);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(workspaceValidator, calendarAccessValidator, calendarExternalEventOperationService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(calendarExternalEventOperationService).updateCalendarEventDates(integrationInfoDto, vo);
    }

    @Test
    void should_not_update_event_date_when_account_is_not_a_calendar_member() {
        CalendarEventDateUpdateRequest request = new CalendarEventDateUpdateRequest();
        request.setCalendarId(CALENDAR_ID);
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarEventUpdateManager.updateEventDate(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarExternalEventOperationService);
    }

    @Test
    void should_update_title_and_description_after_workspace_and_calendar_access_checks() {
        CalendarEventTitleDescriptionUpdateRequest request = new CalendarEventTitleDescriptionUpdateRequest();
        request.setCalendarId(CALENDAR_ID);
        UpdateExternalEventTitleDescriptionVo vo = new UpdateExternalEventTitleDescriptionVo();
        when(updateExternalEventTitleDescriptionToVoConverter.converter(request)).thenReturn(vo);

        BaseResponse response = calendarEventUpdateManager.updateTitleAndDescription(request);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(workspaceValidator, calendarAccessValidator, calendarExternalEventOperationService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(calendarExternalEventOperationService).updateCalendarEventTitleDescription(integrationInfoDto, vo);
    }

    @Test
    void should_not_update_title_and_description_when_account_is_not_a_calendar_member() {
        CalendarEventTitleDescriptionUpdateRequest request = new CalendarEventTitleDescriptionUpdateRequest();
        request.setCalendarId(CALENDAR_ID);
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarEventUpdateManager.updateTitleAndDescription(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarExternalEventOperationService);
    }

    @Test
    void should_delete_event_after_workspace_and_calendar_access_checks() {
        BaseResponse response = calendarEventUpdateManager.deleteEvent(CALENDAR_ID, SOURCE_ID, EVENT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(workspaceValidator, calendarAccessValidator, calendarExternalEventOperationService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);
        inOrder.verify(calendarExternalEventOperationService).deleteCalendarEvent(integrationInfoDto, SOURCE_ID, EVENT_ID);
    }

    @Test
    void should_not_delete_event_when_account_is_not_a_calendar_member() {
        doThrow(new NoAccessException()).when(calendarAccessValidator).validateHasCalendarAccess(ACCOUNT_ID, CALENDAR_ID);

        assertThatThrownBy(() -> calendarEventUpdateManager.deleteEvent(CALENDAR_ID, SOURCE_ID, EVENT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarExternalEventOperationService);
    }

    @Test
    void should_not_delete_event_when_calendar_does_not_exist() {
        when(calendarRetrieveService.retrieveCalendar(CALENDAR_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> calendarEventUpdateManager.deleteEvent(CALENDAR_ID, SOURCE_ID, EVENT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceValidator, calendarAccessValidator, calendarExternalEventOperationService);
    }
}
