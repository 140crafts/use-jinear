package co.jinear.core.manager.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.calendar.CalendarEventFilterRequestToTaskSearchFilterVoConverter;
import co.jinear.core.converter.calendar.CalendarEventsToICalConverter;
import co.jinear.core.converter.calendar.TaskDtoToCalendarEventDtoMapper;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.calendar.CalendarShareKeyDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.calendar.CalendarEventListingResponse;
import co.jinear.core.model.response.calendar.CalendarShareableKeyResponse;
import co.jinear.core.model.vo.calendar.CalendarEventSearchFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.calendar.CalendarExternalEventRetrieveService;
import co.jinear.core.service.calendar.CalendarShareKeyService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.board.TaskBoardListingService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.time.ZonedDateTime;
import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CalendarEventManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String PROJECT_ID = "project-1";
    private static final String SHAREABLE_KEY = "key-1";
    private static final String ICS_CONTENT = "BEGIN:VCALENDAR";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private CalendarEventFilterRequestToTaskSearchFilterVoConverter calendarEventFilterRequestToTaskSearchFilterVoConverter;
    @Mock
    private TaskListingService taskListingService;
    @Mock
    private TaskDtoToCalendarEventDtoMapper taskDtoToCalendarEventDtoMapper;
    @Mock
    private CalendarExternalEventRetrieveService calendarExternalEventRetrieveService;
    @Mock
    private CalendarShareKeyService calendarShareKeyService;
    @Mock
    private CalendarEventsToICalConverter calendarEventsToICalConverter;
    @Mock
    private TaskBoardListingService taskBoardListingService;
    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    private CalendarEventManager calendarEventManager;

    @BeforeEach
    void setUp() {
        calendarEventManager = new CalendarEventManager(
                sessionInfoService,
                workspaceValidator,
                projectMemberRetrieveService,
                calendarEventFilterRequestToTaskSearchFilterVoConverter,
                taskListingService,
                taskDtoToCalendarEventDtoMapper,
                calendarExternalEventRetrieveService,
                calendarShareKeyService,
                calendarEventsToICalConverter,
                taskBoardListingService,
                taskProjectVisibilityMaskService
        );
    }

    @Test
    void should_have_the_related_tasks_hidden_from_the_viewer_masked_with_the_memberships_already_retrieved() {
        CalendarEventManager managerWithRealMask = new CalendarEventManager(
                sessionInfoService,
                workspaceValidator,
                projectMemberRetrieveService,
                calendarEventFilterRequestToTaskSearchFilterVoConverter,
                taskListingService,
                new TaskDtoToCalendarEventDtoMapper(),
                calendarExternalEventRetrieveService,
                calendarShareKeyService,
                calendarEventsToICalConverter,
                taskBoardListingService,
                maskServiceThatRetrievesMembershipsFrom(projectMemberRetrieveService)
        );
        CalendarEventFilterRequest request = new CalendarEventFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        List<ProjectMemberDto> membershipsOfViewer = List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks());
        CalendarEventSearchFilterVo calendarEventSearchFilterVo = new CalendarEventSearchFilterVo();
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(membershipsOfViewer);
        when(calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(request, membershipsOfViewer)).thenReturn(calendarEventSearchFilterVo);
        when(taskListingService.filterTasks(calendarEventSearchFilterVo)).thenReturn(new PageImpl<>(List.of(taskOfViewerWithASubtaskOfSomeoneElse())));

        CalendarEventListingResponse response = managerWithRealMask.filterCalendarEvents(request);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getCalendarEventDtoList().getFirst().getRelatedTask());
        verify(projectMemberRetrieveService, never()).retrieveMemberships(any(), any(), any());
    }

    @Test
    void should_return_task_events_followed_by_external_events() {
        CalendarEventFilterRequest request = buildFilterRequest(null);
        List<ProjectMemberDto> memberships = List.of(buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS));
        CalendarEventSearchFilterVo filterVo = new CalendarEventSearchFilterVo();
        TaskDto taskDto = new TaskDto();
        CalendarEventDto taskEvent = new CalendarEventDto();
        taskEvent.setTitle("task event");
        CalendarEventDto externalEvent = new CalendarEventDto();
        externalEvent.setTitle("external event");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(request, memberships)).thenReturn(filterVo);
        when(taskListingService.filterTasks(filterVo)).thenReturn(new PageImpl<>(List.of(taskDto)));
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, List.of(taskDto))).thenReturn(List.of(taskDto));
        when(taskDtoToCalendarEventDtoMapper.map(taskDto)).thenReturn(taskEvent);
        when(calendarExternalEventRetrieveService.retrieveExternalCalendarTasks(ACCOUNT_ID, filterVo)).thenReturn(List.of(externalEvent));

        CalendarEventListingResponse response = calendarEventManager.filterCalendarEvents(request);

        assertThat(response.getCalendarEventDtoList()).extracting(CalendarEventDto::getTitle).containsExactly("task event", "external event");
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, projectMemberRetrieveService, calendarEventFilterRequestToTaskSearchFilterVoConverter, taskListingService, calendarExternalEventRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarEventFilterRequestToTaskSearchFilterVoConverter).convert(request, memberships);
        inOrder.verify(taskListingService).filterTasks(filterVo);
        inOrder.verify(calendarExternalEventRetrieveService).retrieveExternalCalendarTasks(ACCOUNT_ID, filterVo);
    }

    @Test
    void should_retrieve_memberships_of_the_requested_projects_when_project_ids_are_given() {
        CalendarEventFilterRequest request = buildFilterRequest(List.of(PROJECT_ID));
        List<ProjectMemberDto> memberships = List.of(buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS));
        CalendarEventSearchFilterVo filterVo = new CalendarEventSearchFilterVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID))).thenReturn(memberships);
        when(calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(request, memberships)).thenReturn(filterVo);
        when(taskListingService.filterTasks(filterVo)).thenReturn(new PageImpl<>(List.of()));
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, List.of())).thenReturn(List.of());

        CalendarEventListingResponse response = calendarEventManager.filterCalendarEvents(request);

        assertThat(response.getCalendarEventDtoList()).isEmpty();
        verify(projectMemberRetrieveService, never()).retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_not_filter_when_account_has_no_access_to_workspace() {
        CalendarEventFilterRequest request = buildFilterRequest(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> calendarEventManager.filterCalendarEvents(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMemberRetrieveService, taskListingService, calendarExternalEventRetrieveService);
    }

    @Test
    void should_not_filter_when_a_project_id_is_blank() {
        CalendarEventFilterRequest request = buildFilterRequest(List.of(PROJECT_ID, " "));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> calendarEventManager.filterCalendarEvents(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(projectMemberRetrieveService, taskListingService);
    }

    @Test
    void should_not_filter_when_account_is_not_a_member_of_every_requested_project() {
        CalendarEventFilterRequest request = buildFilterRequest(List.of(PROJECT_ID, "project-2"));
        List<ProjectMemberDto> memberships = List.of(buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID, "project-2"))).thenReturn(memberships);

        assertThatThrownBy(() -> calendarEventManager.filterCalendarEvents(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskListingService, calendarExternalEventRetrieveService);
    }

    @Test
    void should_not_filter_when_guest_is_in_a_project_that_shows_only_own_tasks() {
        CalendarEventFilterRequest request = buildFilterRequest(null);
        List<ProjectMemberDto> memberships = List.of(buildMembership(ProjectMemberRoleType.GUEST, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        assertThatThrownBy(() -> calendarEventManager.filterCalendarEvents(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskListingService);
    }

    @Test
    void should_not_filter_when_a_requested_task_board_is_not_in_the_projects_of_the_account() {
        CalendarEventFilterRequest request = buildFilterRequest(null);
        request.setTaskboardIds(List.of("board-1", "board-2"));
        List<ProjectMemberDto> memberships = List.of(buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskBoardListingService.countAllByWorkspaceIdAndProjectIdInAndTaskBoardIdInAndPassiveIdIsNull(WORKSPACE_ID, List.of(PROJECT_ID), List.of("board-1", "board-2"))).thenReturn(1L);

        assertThatThrownBy(() -> calendarEventManager.filterCalendarEvents(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskListingService);
    }

    @Test
    void should_filter_when_every_requested_task_board_is_in_the_projects_of_the_account() {
        CalendarEventFilterRequest request = buildFilterRequest(null);
        request.setTaskboardIds(List.of("board-1"));
        List<ProjectMemberDto> memberships = List.of(buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS));
        CalendarEventSearchFilterVo filterVo = new CalendarEventSearchFilterVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskBoardListingService.countAllByWorkspaceIdAndProjectIdInAndTaskBoardIdInAndPassiveIdIsNull(WORKSPACE_ID, List.of(PROJECT_ID), List.of("board-1"))).thenReturn(1L);
        when(calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(request, memberships)).thenReturn(filterVo);
        when(taskListingService.filterTasks(filterVo)).thenReturn(new PageImpl<>(List.of()));
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, List.of())).thenReturn(List.of());

        CalendarEventListingResponse response = calendarEventManager.filterCalendarEvents(request);

        assertThat(response.getCalendarEventDtoList()).isEmpty();
    }

    @Test
    void should_retrieve_shareable_key_after_workspace_access_check() {
        CalendarShareKeyDto calendarShareKeyDto = new CalendarShareKeyDto();
        calendarShareKeyDto.setShareableKey(SHAREABLE_KEY);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(calendarShareKeyService.retrieveShareableKey(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(calendarShareKeyDto);

        CalendarShareableKeyResponse response = calendarEventManager.retrieveShareableKey(WORKSPACE_ID);

        assertThat(response.getCalendarShareKeyDto()).isSameAs(calendarShareKeyDto);
        InOrder inOrder = inOrder(workspaceValidator, calendarShareKeyService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarShareKeyService).retrieveShareableKey(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_not_retrieve_shareable_key_when_account_has_no_access_to_workspace() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> calendarEventManager.retrieveShareableKey(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarShareKeyService);
    }

    @Test
    void should_refresh_shareable_key_after_workspace_access_check() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        BaseResponse response = calendarEventManager.refreshShareableKey(WORKSPACE_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(workspaceValidator, calendarShareKeyService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(calendarShareKeyService).refreshShareableKey(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_not_refresh_shareable_key_when_account_has_no_access_to_workspace() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> calendarEventManager.refreshShareableKey(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(calendarShareKeyService);
    }

    @Test
    void should_export_task_events_of_the_key_owner_as_ical_string() {
        CalendarShareKeyDto calendarShareKeyDto = new CalendarShareKeyDto();
        calendarShareKeyDto.setAccountId(ACCOUNT_ID);
        calendarShareKeyDto.setWorkspaceId(WORKSPACE_ID);
        List<ProjectMemberDto> memberships = List.of(buildMembership(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS));
        CalendarEventSearchFilterVo filterVo = new CalendarEventSearchFilterVo();
        TaskDto taskDto = new TaskDto();
        CalendarEventDto taskEvent = new CalendarEventDto();
        when(calendarShareKeyService.retrieveShareableKey(SHAREABLE_KEY)).thenReturn(calendarShareKeyDto);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(any(String.class), any(ZonedDateTime.class), any(ZonedDateTime.class), any())).thenReturn(filterVo);
        when(taskListingService.filterTasks(filterVo)).thenReturn(new PageImpl<>(List.of(taskDto)));
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, List.of(taskDto))).thenReturn(List.of(taskDto));
        when(taskDtoToCalendarEventDtoMapper.map(taskDto)).thenReturn(taskEvent);
        when(calendarEventsToICalConverter.getICalendarString(WORKSPACE_ID, List.of(taskEvent))).thenReturn(ICS_CONTENT);

        String result = calendarEventManager.exportWorkspaceCalendarEvents(SHAREABLE_KEY);

        assertThat(result).isEqualTo(ICS_CONTENT);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verifyNoInteractions(sessionInfoService, calendarExternalEventRetrieveService);
    }

    @Test
    void should_not_export_when_share_key_is_unknown() {
        when(calendarShareKeyService.retrieveShareableKey(SHAREABLE_KEY)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> calendarEventManager.exportWorkspaceCalendarEvents(SHAREABLE_KEY))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceValidator, taskListingService);
    }

    @Test
    void should_not_export_when_key_owner_has_no_access_to_workspace() {
        CalendarShareKeyDto calendarShareKeyDto = new CalendarShareKeyDto();
        calendarShareKeyDto.setAccountId(ACCOUNT_ID);
        calendarShareKeyDto.setWorkspaceId(WORKSPACE_ID);
        when(calendarShareKeyService.retrieveShareableKey(SHAREABLE_KEY)).thenReturn(calendarShareKeyDto);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> calendarEventManager.exportWorkspaceCalendarEvents(SHAREABLE_KEY))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskListingService, calendarEventsToICalConverter);
    }

    private CalendarEventFilterRequest buildFilterRequest(List<String> projectIdList) {
        CalendarEventFilterRequest request = new CalendarEventFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectIdList(projectIdList);
        return request;
    }

    private ProjectMemberDto buildMembership(ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        projectDto.setTaskVisibility(taskVisibility);
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setAccountId(ACCOUNT_ID);
        projectMemberDto.setWorkspaceId(WORKSPACE_ID);
        projectMemberDto.setProjectId(PROJECT_ID);
        projectMemberDto.setProject(projectDto);
        projectMemberDto.setRole(role);
        return projectMemberDto;
    }
}
