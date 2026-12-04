package co.jinear.core.calendar;

import co.jinear.core.converter.calendar.CalendarEventFilterRequestToTaskSearchFilterVoConverter;
import co.jinear.core.converter.calendar.CalendarEventsToICalConverter;
import co.jinear.core.converter.calendar.TaskDtoToCalendarEventDtoMapper;
import co.jinear.core.manager.calendar.CalendarEventManager;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.response.calendar.CalendarEventListingResponse;
import co.jinear.core.model.vo.calendar.CalendarEventSearchFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.calendar.CalendarExternalEventRetrieveService;
import co.jinear.core.service.calendar.CalendarShareKeyService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.board.TaskBoardListingService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;

class CalendarEventManagerResponseTest {

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final CalendarEventFilterRequestToTaskSearchFilterVoConverter calendarEventFilterRequestToTaskSearchFilterVoConverter = Mockito.mock(CalendarEventFilterRequestToTaskSearchFilterVoConverter.class);
    private final TaskListingService taskListingService = Mockito.mock(TaskListingService.class);
    private final CalendarEventManager calendarEventManager = new CalendarEventManager(
            sessionInfoService,
            Mockito.mock(WorkspaceValidator.class),
            teamMemberRetrieveService,
            calendarEventFilterRequestToTaskSearchFilterVoConverter,
            taskListingService,
            new TaskDtoToCalendarEventDtoMapper(),
            Mockito.mock(CalendarExternalEventRetrieveService.class),
            Mockito.mock(CalendarShareKeyService.class),
            Mockito.mock(CalendarEventsToICalConverter.class),
            Mockito.mock(TaskBoardListingService.class),
            maskServiceThatRetrievesMembershipsFrom(teamMemberRetrieveService));

    @Test
    void theTaskEventsHaveTheRelatedTasksHiddenFromTheViewerMaskedWithTheMembershipsAlreadyRetrieved() {
        CalendarEventFilterRequest request = new CalendarEventFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        List<TeamMemberDto> membershipsOfViewer = List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks());
        CalendarEventSearchFilterVo calendarEventSearchFilterVo = new CalendarEventSearchFilterVo();
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        Mockito.when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(membershipsOfViewer);
        Mockito.when(calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(request, membershipsOfViewer)).thenReturn(calendarEventSearchFilterVo);
        Mockito.when(taskListingService.filterTasks(calendarEventSearchFilterVo)).thenReturn(new PageImpl<>(List.of(taskOfViewerWithASubtaskOfSomeoneElse())));

        CalendarEventListingResponse response = calendarEventManager.filterCalendarEvents(request);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getCalendarEventDtoList().getFirst().getRelatedTask());
        Mockito.verify(teamMemberRetrieveService, Mockito.never()).retrieveMemberships(Mockito.any(), Mockito.any(), Mockito.any());
    }
}
