package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspacePrefetchRequestConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.manager.calendar.CalendarEventManager;
import co.jinear.core.manager.calendar.CalendarMemberManager;
import co.jinear.core.manager.material.MaterialListingManager;
import co.jinear.core.manager.note.NoteFilterManager;
import co.jinear.core.manager.notebook.NotebookListingManager;
import co.jinear.core.manager.notification.NotificationEventListingManager;
import co.jinear.core.manager.project.ProjectMemberManager;
import co.jinear.core.manager.project.ProjectRetrieveManager;
import co.jinear.core.manager.project.ProjectWorkflowStatusManager;
import co.jinear.core.manager.task.TaskCustomFieldManager;
import co.jinear.core.manager.task.TaskListingManager;
import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.manager.topic.TopicListingManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspacePrefetchDto;
import co.jinear.core.model.dto.workspace.WorkspacePrefetchNotebookDto;
import co.jinear.core.model.dto.workspace.WorkspacePrefetchTeamDto;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.request.material.MaterialSearchRequest;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.request.workspace.WorkspacePrefetchMaterialFilterRequest;
import co.jinear.core.model.request.workspace.WorkspacePrefetchRequest;
import co.jinear.core.model.request.workspace.WorkspacePrefetchTimespanRequest;
import co.jinear.core.model.response.calendar.CalendarEventListingResponse;
import co.jinear.core.model.response.calendar.CalendarMemberListingResponse;
import co.jinear.core.model.response.material.ParentMaterialDtoResponse;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.response.notebook.NotebookListingResponse;
import co.jinear.core.model.response.notification.NotificationEventListingResponse;
import co.jinear.core.model.response.notification.RetrieveUnreadNotificationEventCountResponse;
import co.jinear.core.model.response.task.TaskListingPaginatedResponse;
import co.jinear.core.model.response.task.TaskPaginatedMediaResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldListingResponse;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamMembershipsResponse;
import co.jinear.core.model.response.team.TeamWorkflowStatusListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByTeamIdResponse;
import co.jinear.core.model.response.workspace.WorkspaceActivityListResponse;
import co.jinear.core.model.response.workspace.WorkspaceMediaLimitResponse;
import co.jinear.core.model.response.workspace.WorkspacePrefetchResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspacePrefetchManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String FIRST_TEAM_ID = "team-1";
    private static final String SECOND_TEAM_ID = "team-2";
    private static final String FIRST_NOTEBOOK_ID = "notebook-1";
    private static final String SECOND_NOTEBOOK_ID = "notebook-2";
    private static final String THIRD_NOTEBOOK_ID = "notebook-3";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private WorkspacePrefetchRequestConverter workspacePrefetchRequestConverter;
    @Mock
    private ProjectRetrieveManager projectRetrieveManager;
    @Mock
    private ProjectMemberManager projectMemberManager;
    @Mock
    private WorkspaceActivityFilterManager workspaceActivityFilterManager;
    @Mock
    private TaskListingManager taskListingManager;
    @Mock
    private NotificationEventListingManager notificationEventListingManager;
    @Mock
    private CalendarMemberManager calendarMemberManager;
    @Mock
    private WorkspaceMediaManager workspaceMediaManager;
    @Mock
    private CalendarEventManager calendarEventManager;
    @Mock
    private MaterialListingManager materialListingManager;
    @Mock
    private ProjectWorkflowStatusManager projectWorkflowStatusManager;
    @Mock
    private TaskMediaManager taskMediaManager;
    @Mock
    private TopicListingManager topicListingManager;
    @Mock
    private NotebookListingManager notebookListingManager;
    @Mock
    private NoteFilterManager noteFilterManager;
    @Mock
    private TaskCustomFieldManager taskCustomFieldManager;

    private WorkspacePrefetchManager workspacePrefetchManager;

    private final TeamListingResponse workspaceTeams = new TeamListingResponse();
    private final WorkspaceActivityListResponse workspaceActivities = new WorkspaceActivityListResponse();
    private final TaskListingPaginatedResponse assignedTasks = new TaskListingPaginatedResponse();
    private final TopicsGroupedByTeamIdResponse topicsOfAccountActiveTeamsGroupedByTeamId = new TopicsGroupedByTeamIdResponse();
    private final NotificationEventListingResponse notifications = new NotificationEventListingResponse();
    private final RetrieveUnreadNotificationEventCountResponse unreadNotificationCount = new RetrieveUnreadNotificationEventCountResponse();
    private final CalendarMemberListingResponse calendarMemberships = new CalendarMemberListingResponse();
    private final WorkspaceMediaLimitResponse workspaceMediaLimits = new WorkspaceMediaLimitResponse();
    private final NotePaginatedResponse draftNotes = buildNotePage(List.of());

    @BeforeEach
    void setUp() {
        workspacePrefetchManager = new WorkspacePrefetchManager(
                sessionInfoService,
                workspaceValidator,
                workspacePrefetchRequestConverter,
                projectRetrieveManager,
                projectMemberManager,
                workspaceActivityFilterManager,
                taskListingManager,
                notificationEventListingManager,
                calendarMemberManager,
                workspaceMediaManager,
                calendarEventManager,
                materialListingManager,
                projectWorkflowStatusManager,
                taskMediaManager,
                topicListingManager,
                notebookListingManager,
                noteFilterManager,
                taskCustomFieldManager
        );
    }

    @Test
    void should_build_full_prefetch_bundle() {
        WorkspacePrefetchTimespanRequest timespan = new WorkspacePrefetchTimespanRequest();
        WorkspacePrefetchMaterialFilterRequest materialFilter = new WorkspacePrefetchMaterialFilterRequest();
        WorkspacePrefetchRequest request = buildRequest(List.of(timespan), List.of(materialFilter), null, true);
        CalendarEventFilterRequest calendarEventFilterRequest = new CalendarEventFilterRequest();
        CalendarEventListingResponse calendarEvents = new CalendarEventListingResponse();
        MaterialSearchRequest materialSearchRequest = new MaterialSearchRequest();
        ParentMaterialDtoResponse materials = new ParentMaterialDtoResponse();
        TaskFilterRequest teamTaskFilterRequest = new TaskFilterRequest();
        TaskListingPaginatedResponse teamTasks = new TaskListingPaginatedResponse();
        TeamWorkflowStatusListingResponse workflowStatuses = new TeamWorkflowStatusListingResponse();
        TeamMemberListingResponse members = new TeamMemberListingResponse();
        TopicSearchResponse topics = new TopicSearchResponse();
        TaskCustomFieldListingResponse customFields = new TaskCustomFieldListingResponse();
        TaskPaginatedMediaResponse taskMedia = new TaskPaginatedMediaResponse();
        NoteFilterRequest notebookNoteFilterRequest = new NoteFilterRequest();
        NotePaginatedResponse notebookNotes = buildNotePage(List.of(new NoteDto()));
        stubWorkspaceWideSections(List.of(FIRST_TEAM_ID), List.of(FIRST_NOTEBOOK_ID));
        when(workspacePrefetchRequestConverter.mapCalendarEventFilter(WORKSPACE_ID, timespan)).thenReturn(calendarEventFilterRequest);
        when(calendarEventManager.filterCalendarEvents(calendarEventFilterRequest)).thenReturn(calendarEvents);
        when(workspacePrefetchRequestConverter.mapMaterialSearch(WORKSPACE_ID, materialFilter)).thenReturn(materialSearchRequest);
        when(materialListingManager.search(materialSearchRequest)).thenReturn(materials);
        when(workspacePrefetchRequestConverter.mapProjectTaskFilter(WORKSPACE_ID, FIRST_TEAM_ID)).thenReturn(teamTaskFilterRequest);
        when(taskListingManager.filterTasks(teamTaskFilterRequest)).thenReturn(teamTasks);
        when(projectWorkflowStatusManager.retrieveAllFromProject(FIRST_TEAM_ID)).thenReturn(workflowStatuses);
        when(projectMemberManager.retrieveProjectMembers(FIRST_TEAM_ID, 0)).thenReturn(members);
        when(topicListingManager.searchProjectTopics(FIRST_TEAM_ID, "")).thenReturn(topics);
        when(taskCustomFieldManager.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(FIRST_TEAM_ID)).thenReturn(customFields);
        when(taskMediaManager.retrieveTaskMediaListFromProject(FIRST_TEAM_ID, 0)).thenReturn(taskMedia);
        when(workspacePrefetchRequestConverter.mapNoteFilter(WORKSPACE_ID, FIRST_NOTEBOOK_ID)).thenReturn(notebookNoteFilterRequest);
        when(noteFilterManager.filter(notebookNoteFilterRequest)).thenReturn(notebookNotes);

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        WorkspacePrefetchDto workspacePrefetchDto = response.getWorkspacePrefetchDto();
        assertThat(workspacePrefetchDto.getWorkspaceTeams()).isSameAs(workspaceTeams);
        assertThat(workspacePrefetchDto.getTeamMemberships().getTeamMemberDtoList()).extracting(TeamMemberDto::getTeamId).containsExactly(FIRST_TEAM_ID);
        assertThat(workspacePrefetchDto.getWorkspaceActivities()).isSameAs(workspaceActivities);
        assertThat(workspacePrefetchDto.getAssignedTasks()).isSameAs(assignedTasks);
        assertThat(workspacePrefetchDto.getTopicsOfAccountActiveTeamsGroupedByTeamId()).isSameAs(topicsOfAccountActiveTeamsGroupedByTeamId);
        assertThat(workspacePrefetchDto.getNotifications()).isSameAs(notifications);
        assertThat(workspacePrefetchDto.getUnreadNotificationCount()).isSameAs(unreadNotificationCount);
        assertThat(workspacePrefetchDto.getCalendarMemberships()).isSameAs(calendarMemberships);
        assertThat(workspacePrefetchDto.getCalendarEvents()).containsExactly(calendarEvents);
        assertThat(workspacePrefetchDto.getWorkspaceMediaLimits()).isSameAs(workspaceMediaLimits);
        assertThat(workspacePrefetchDto.getMaterials()).containsExactly(materials);
        assertThat(workspacePrefetchDto.getDraftNotes()).isSameAs(draftNotes);
        assertThat(workspacePrefetchDto.getNotebooks().getNotebookDtoPageDto().getContent()).extracting(NotebookDto::getNotebookId).containsExactly(FIRST_NOTEBOOK_ID);
        assertThat(workspacePrefetchDto.getTeams()).hasSize(1);
        WorkspacePrefetchTeamDto workspacePrefetchTeamDto = workspacePrefetchDto.getTeams().getFirst();
        assertThat(workspacePrefetchTeamDto.getTeamId()).isEqualTo(FIRST_TEAM_ID);
        assertThat(workspacePrefetchTeamDto.getTasks()).isSameAs(teamTasks);
        assertThat(workspacePrefetchTeamDto.getWorkflowStatuses()).isSameAs(workflowStatuses);
        assertThat(workspacePrefetchTeamDto.getMembers()).isSameAs(members);
        assertThat(workspacePrefetchTeamDto.getTopics()).isSameAs(topics);
        assertThat(workspacePrefetchTeamDto.getWorkspaceAndTeamCustomFieldsCombined()).isSameAs(customFields);
        assertThat(workspacePrefetchTeamDto.getTaskMedia()).isSameAs(taskMedia);
        assertThat(workspacePrefetchDto.getNotebookNotes()).hasSize(1);
        WorkspacePrefetchNotebookDto workspacePrefetchNotebookDto = workspacePrefetchDto.getNotebookNotes().getFirst();
        assertThat(workspacePrefetchNotebookDto.getNotebookId()).isEqualTo(FIRST_NOTEBOOK_ID);
        assertThat(workspacePrefetchNotebookDto.getNotes()).isSameAs(notebookNotes);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_stop_populating_teams_when_team_limit_is_reached() {
        WorkspacePrefetchRequest request = buildRequest(List.of(), List.of(), 1, false);
        stubWorkspaceWideSections(List.of(FIRST_TEAM_ID, SECOND_TEAM_ID), List.of());
        stubTeamSections(FIRST_TEAM_ID);

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        List<WorkspacePrefetchTeamDto> teams = response.getWorkspacePrefetchDto().getTeams();
        assertThat(teams).extracting(WorkspacePrefetchTeamDto::getTeamId).containsExactly(FIRST_TEAM_ID);
        verify(projectWorkflowStatusManager, never()).retrieveAllFromProject(SECOND_TEAM_ID);
        verify(projectMemberManager, never()).retrieveProjectMembers(SECOND_TEAM_ID, 0);
    }

    @Test
    void should_populate_every_team_when_team_limit_is_not_given() {
        WorkspacePrefetchRequest request = buildRequest(List.of(), List.of(), null, false);
        stubWorkspaceWideSections(List.of(FIRST_TEAM_ID, SECOND_TEAM_ID), List.of());
        stubTeamSections(FIRST_TEAM_ID);
        stubTeamSections(SECOND_TEAM_ID);

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        List<WorkspacePrefetchTeamDto> teams = response.getWorkspacePrefetchDto().getTeams();
        assertThat(teams).extracting(WorkspacePrefetchTeamDto::getTeamId).containsExactly(FIRST_TEAM_ID, SECOND_TEAM_ID);
        assertThat(teams).extracting(WorkspacePrefetchTeamDto::getTaskMedia).containsOnlyNulls();
        verifyNoInteractions(taskMediaManager);
    }

    @Test
    void should_return_empty_calendar_events_and_materials_when_none_are_requested() {
        WorkspacePrefetchRequest request = buildRequest(List.of(), List.of(), null, false);
        stubWorkspaceWideSections(List.of(), List.of());

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        WorkspacePrefetchDto workspacePrefetchDto = response.getWorkspacePrefetchDto();
        assertThat(workspacePrefetchDto.getCalendarEvents()).isEmpty();
        assertThat(workspacePrefetchDto.getMaterials()).isEmpty();
        assertThat(workspacePrefetchDto.getTeams()).isEmpty();
        assertThat(workspacePrefetchDto.getNotebookNotes()).isEmpty();
        verifyNoInteractions(calendarEventManager, materialListingManager);
    }

    @Test
    void should_populate_notebook_notes_until_first_notebook_with_notes() {
        WorkspacePrefetchRequest request = buildRequest(List.of(), List.of(), null, false);
        NoteFilterRequest firstNotebookFilter = new NoteFilterRequest();
        NoteFilterRequest secondNotebookFilter = new NoteFilterRequest();
        NotePaginatedResponse emptyNotes = buildNotePage(List.of());
        NotePaginatedResponse filledNotes = buildNotePage(List.of(new NoteDto()));
        stubWorkspaceWideSections(List.of(), List.of(FIRST_NOTEBOOK_ID, SECOND_NOTEBOOK_ID, THIRD_NOTEBOOK_ID));
        when(workspacePrefetchRequestConverter.mapNoteFilter(WORKSPACE_ID, FIRST_NOTEBOOK_ID)).thenReturn(firstNotebookFilter);
        when(workspacePrefetchRequestConverter.mapNoteFilter(WORKSPACE_ID, SECOND_NOTEBOOK_ID)).thenReturn(secondNotebookFilter);
        when(noteFilterManager.filter(firstNotebookFilter)).thenReturn(emptyNotes);
        when(noteFilterManager.filter(secondNotebookFilter)).thenReturn(filledNotes);

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        List<WorkspacePrefetchNotebookDto> notebookNotes = response.getWorkspacePrefetchDto().getNotebookNotes();
        assertThat(notebookNotes).extracting(WorkspacePrefetchNotebookDto::getNotebookId).containsExactly(FIRST_NOTEBOOK_ID, SECOND_NOTEBOOK_ID);
        assertThat(notebookNotes.get(1).getNotes()).isSameAs(filledNotes);
        verify(workspacePrefetchRequestConverter, never()).mapNoteFilter(WORKSPACE_ID, THIRD_NOTEBOOK_ID);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        WorkspacePrefetchRequest request = buildRequest(List.of(), List.of(), null, false);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspacePrefetchManager.prefetch(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectRetrieveManager, projectMemberManager, workspaceActivityFilterManager, taskListingManager, notificationEventListingManager, calendarMemberManager, workspaceMediaManager, notebookListingManager);
    }

    private void stubWorkspaceWideSections(List<String> teamIds, List<String> notebookIds) {
        WorkspaceActivityFilterRequest workspaceActivityFilterRequest = new WorkspaceActivityFilterRequest();
        TaskFilterRequest assignedTaskFilterRequest = new TaskFilterRequest();
        NoteFilterRequest draftNoteFilterRequest = new NoteFilterRequest();
        TeamMembershipsResponse teamMemberships = buildMemberships(teamIds);
        NotebookListingResponse notebooks = buildNotebookPage(notebookIds);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveManager.retrieveWorkspaceProjects(WORKSPACE_ID)).thenReturn(workspaceTeams);
        when(projectMemberManager.retrieveMemberships(WORKSPACE_ID)).thenReturn(teamMemberships);
        when(workspacePrefetchRequestConverter.mapActivityFilter(WORKSPACE_ID)).thenReturn(workspaceActivityFilterRequest);
        when(workspaceActivityFilterManager.filterActivities(workspaceActivityFilterRequest)).thenReturn(workspaceActivities);
        when(workspacePrefetchRequestConverter.mapAssignedTaskFilter(WORKSPACE_ID, ACCOUNT_ID)).thenReturn(assignedTaskFilterRequest);
        when(taskListingManager.filterTasks(assignedTaskFilterRequest)).thenReturn(assignedTasks);
        when(topicListingManager.retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(WORKSPACE_ID)).thenReturn(topicsOfAccountActiveTeamsGroupedByTeamId);
        when(notificationEventListingManager.retrieveNotificationsWithoutMarkingAsRead(WORKSPACE_ID, 0)).thenReturn(notifications);
        when(notificationEventListingManager.retrieveUnreadNotificationCount(WORKSPACE_ID)).thenReturn(unreadNotificationCount);
        when(calendarMemberManager.retrieveMemberCalendars(WORKSPACE_ID)).thenReturn(calendarMemberships);
        when(workspaceMediaManager.retrieveLimits(WORKSPACE_ID)).thenReturn(workspaceMediaLimits);
        when(notebookListingManager.listWorkspaceNotebooks(WORKSPACE_ID, 0)).thenReturn(notebooks);
        when(workspacePrefetchRequestConverter.mapNoteFilter(eq(WORKSPACE_ID), isNull())).thenReturn(draftNoteFilterRequest);
        when(noteFilterManager.filter(draftNoteFilterRequest)).thenReturn(draftNotes);
    }

    private void stubTeamSections(String teamId) {
        TaskFilterRequest teamTaskFilterRequest = new TaskFilterRequest();
        when(workspacePrefetchRequestConverter.mapProjectTaskFilter(WORKSPACE_ID, teamId)).thenReturn(teamTaskFilterRequest);
        when(taskListingManager.filterTasks(teamTaskFilterRequest)).thenReturn(new TaskListingPaginatedResponse());
        when(projectWorkflowStatusManager.retrieveAllFromProject(teamId)).thenReturn(new TeamWorkflowStatusListingResponse());
        when(projectMemberManager.retrieveProjectMembers(teamId, 0)).thenReturn(new TeamMemberListingResponse());
        when(topicListingManager.searchProjectTopics(teamId, "")).thenReturn(new TopicSearchResponse());
        when(taskCustomFieldManager.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(teamId)).thenReturn(new TaskCustomFieldListingResponse());
    }

    private WorkspacePrefetchRequest buildRequest(List<WorkspacePrefetchTimespanRequest> timespans, List<WorkspacePrefetchMaterialFilterRequest> materialFilters, Integer teamLimit, boolean includeTeamTaskMedia) {
        WorkspacePrefetchRequest request = new WorkspacePrefetchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setCalendarTimespans(timespans);
        request.setMaterialFilters(materialFilters);
        request.setTeamLimit(teamLimit);
        request.setIncludeTeamTaskMedia(includeTeamTaskMedia);
        return request;
    }

    private TeamMembershipsResponse buildMemberships(List<String> teamIds) {
        List<TeamMemberDto> memberships = teamIds.stream()
                .map(this::buildMembership)
                .toList();
        TeamMembershipsResponse teamMembershipsResponse = new TeamMembershipsResponse();
        teamMembershipsResponse.setTeamMemberDtoList(memberships);
        return teamMembershipsResponse;
    }

    private TeamMemberDto buildMembership(String teamId) {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamId(teamId);
        return teamMemberDto;
    }

    private NotebookListingResponse buildNotebookPage(List<String> notebookIds) {
        List<NotebookDto> notebookDtos = notebookIds.stream()
                .map(this::buildNotebook)
                .toList();
        PageImpl<NotebookDto> notebookPage = new PageImpl<>(notebookDtos);
        NotebookListingResponse notebookListingResponse = new NotebookListingResponse();
        notebookListingResponse.setNotebookDtoPageDto(new PageDto<>(notebookPage));
        return notebookListingResponse;
    }

    private NotebookDto buildNotebook(String notebookId) {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(notebookId);
        return notebookDto;
    }

    private static NotePaginatedResponse buildNotePage(List<NoteDto> noteDtos) {
        PageImpl<NoteDto> notePage = new PageImpl<>(noteDtos);
        NotePaginatedResponse notePaginatedResponse = new NotePaginatedResponse();
        notePaginatedResponse.setNoteDtoPageDto(new PageDto<>(notePage));
        return notePaginatedResponse;
    }
}
