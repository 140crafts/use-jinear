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
import co.jinear.core.model.dto.project.member.CurrentAccountProjectMembershipDto;
import co.jinear.core.model.dto.workspace.WorkspacePrefetchDto;
import co.jinear.core.model.dto.workspace.WorkspacePrefetchNotebookDto;
import co.jinear.core.model.dto.workspace.WorkspacePrefetchProjectDto;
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
import co.jinear.core.model.response.project.CurrentAccountProjectMembershipsResponse;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
import co.jinear.core.model.response.task.TaskListingPaginatedResponse;
import co.jinear.core.model.response.task.TaskPaginatedMediaResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByProjectIdResponse;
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
    private static final String FIRST_PROJECT_ID = "project-1";
    private static final String SECOND_PROJECT_ID = "project-2";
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

    private final ProjectListingResponse workspaceProjects = new ProjectListingResponse();
    private final WorkspaceActivityListResponse workspaceActivities = new WorkspaceActivityListResponse();
    private final TaskListingPaginatedResponse assignedTasks = new TaskListingPaginatedResponse();
    private final TopicsGroupedByProjectIdResponse topicsOfAccountActiveProjectsGroupedByProjectId = new TopicsGroupedByProjectIdResponse();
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
        TaskFilterRequest projectTaskFilterRequest = new TaskFilterRequest();
        TaskListingPaginatedResponse projectTasks = new TaskListingPaginatedResponse();
        ProjectWorkflowStatusListingResponse workflowStatuses = new ProjectWorkflowStatusListingResponse();
        ProjectMemberListingResponse members = new ProjectMemberListingResponse();
        TopicSearchResponse topics = new TopicSearchResponse();
        TaskCustomFieldListingResponse customFields = new TaskCustomFieldListingResponse();
        TaskPaginatedMediaResponse taskMedia = new TaskPaginatedMediaResponse();
        NoteFilterRequest notebookNoteFilterRequest = new NoteFilterRequest();
        NotePaginatedResponse notebookNotes = buildNotePage(List.of(new NoteDto()));
        stubWorkspaceWideSections(List.of(FIRST_PROJECT_ID), List.of(FIRST_NOTEBOOK_ID));
        when(workspacePrefetchRequestConverter.mapCalendarEventFilter(WORKSPACE_ID, timespan)).thenReturn(calendarEventFilterRequest);
        when(calendarEventManager.filterCalendarEvents(calendarEventFilterRequest)).thenReturn(calendarEvents);
        when(workspacePrefetchRequestConverter.mapMaterialSearch(WORKSPACE_ID, materialFilter)).thenReturn(materialSearchRequest);
        when(materialListingManager.search(materialSearchRequest)).thenReturn(materials);
        when(workspacePrefetchRequestConverter.mapProjectTaskFilter(WORKSPACE_ID, FIRST_PROJECT_ID)).thenReturn(projectTaskFilterRequest);
        when(taskListingManager.filterTasks(projectTaskFilterRequest)).thenReturn(projectTasks);
        when(projectWorkflowStatusManager.retrieveAllFromProject(FIRST_PROJECT_ID)).thenReturn(workflowStatuses);
        when(projectMemberManager.retrieveProjectMembers(FIRST_PROJECT_ID, 0)).thenReturn(members);
        when(topicListingManager.searchProjectTopics(FIRST_PROJECT_ID, "")).thenReturn(topics);
        when(taskCustomFieldManager.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(FIRST_PROJECT_ID)).thenReturn(customFields);
        when(taskMediaManager.retrieveTaskMediaListFromProject(FIRST_PROJECT_ID, 0)).thenReturn(taskMedia);
        when(workspacePrefetchRequestConverter.mapNoteFilter(WORKSPACE_ID, FIRST_NOTEBOOK_ID)).thenReturn(notebookNoteFilterRequest);
        when(noteFilterManager.filter(notebookNoteFilterRequest)).thenReturn(notebookNotes);

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        WorkspacePrefetchDto workspacePrefetchDto = response.getWorkspacePrefetchDto();
        assertThat(workspacePrefetchDto.getWorkspaceProjects()).isSameAs(workspaceProjects);
        assertThat(workspacePrefetchDto.getProjectMemberships().getCurrentAccountProjectMembershipDtoList()).extracting(CurrentAccountProjectMembershipDto::getProjectId).containsExactly(FIRST_PROJECT_ID);
        assertThat(workspacePrefetchDto.getWorkspaceActivities()).isSameAs(workspaceActivities);
        assertThat(workspacePrefetchDto.getAssignedTasks()).isSameAs(assignedTasks);
        assertThat(workspacePrefetchDto.getTopicsOfAccountActiveProjectsGroupedByProjectId()).isSameAs(topicsOfAccountActiveProjectsGroupedByProjectId);
        assertThat(workspacePrefetchDto.getNotifications()).isSameAs(notifications);
        assertThat(workspacePrefetchDto.getUnreadNotificationCount()).isSameAs(unreadNotificationCount);
        assertThat(workspacePrefetchDto.getCalendarMemberships()).isSameAs(calendarMemberships);
        assertThat(workspacePrefetchDto.getCalendarEvents()).containsExactly(calendarEvents);
        assertThat(workspacePrefetchDto.getWorkspaceMediaLimits()).isSameAs(workspaceMediaLimits);
        assertThat(workspacePrefetchDto.getMaterials()).containsExactly(materials);
        assertThat(workspacePrefetchDto.getDraftNotes()).isSameAs(draftNotes);
        assertThat(workspacePrefetchDto.getNotebooks().getNotebookDtoPageDto().getContent()).extracting(NotebookDto::getNotebookId).containsExactly(FIRST_NOTEBOOK_ID);
        assertThat(workspacePrefetchDto.getProjects()).hasSize(1);
        WorkspacePrefetchProjectDto workspacePrefetchProjectDto = workspacePrefetchDto.getProjects().getFirst();
        assertThat(workspacePrefetchProjectDto.getProjectId()).isEqualTo(FIRST_PROJECT_ID);
        assertThat(workspacePrefetchProjectDto.getTasks()).isSameAs(projectTasks);
        assertThat(workspacePrefetchProjectDto.getWorkflowStatuses()).isSameAs(workflowStatuses);
        assertThat(workspacePrefetchProjectDto.getMembers()).isSameAs(members);
        assertThat(workspacePrefetchProjectDto.getTopics()).isSameAs(topics);
        assertThat(workspacePrefetchProjectDto.getWorkspaceAndProjectCustomFieldsCombined()).isSameAs(customFields);
        assertThat(workspacePrefetchProjectDto.getTaskMedia()).isSameAs(taskMedia);
        assertThat(workspacePrefetchDto.getNotebookNotes()).hasSize(1);
        WorkspacePrefetchNotebookDto workspacePrefetchNotebookDto = workspacePrefetchDto.getNotebookNotes().getFirst();
        assertThat(workspacePrefetchNotebookDto.getNotebookId()).isEqualTo(FIRST_NOTEBOOK_ID);
        assertThat(workspacePrefetchNotebookDto.getNotes()).isSameAs(notebookNotes);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_stop_populating_projects_when_project_limit_is_reached() {
        WorkspacePrefetchRequest request = buildRequest(List.of(), List.of(), 1, false);
        stubWorkspaceWideSections(List.of(FIRST_PROJECT_ID, SECOND_PROJECT_ID), List.of());
        stubProjectSections(FIRST_PROJECT_ID);

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        List<WorkspacePrefetchProjectDto> projects = response.getWorkspacePrefetchDto().getProjects();
        assertThat(projects).extracting(WorkspacePrefetchProjectDto::getProjectId).containsExactly(FIRST_PROJECT_ID);
        verify(projectWorkflowStatusManager, never()).retrieveAllFromProject(SECOND_PROJECT_ID);
        verify(projectMemberManager, never()).retrieveProjectMembers(SECOND_PROJECT_ID, 0);
    }

    @Test
    void should_populate_every_project_when_project_limit_is_not_given() {
        WorkspacePrefetchRequest request = buildRequest(List.of(), List.of(), null, false);
        stubWorkspaceWideSections(List.of(FIRST_PROJECT_ID, SECOND_PROJECT_ID), List.of());
        stubProjectSections(FIRST_PROJECT_ID);
        stubProjectSections(SECOND_PROJECT_ID);

        WorkspacePrefetchResponse response = workspacePrefetchManager.prefetch(request);

        List<WorkspacePrefetchProjectDto> projects = response.getWorkspacePrefetchDto().getProjects();
        assertThat(projects).extracting(WorkspacePrefetchProjectDto::getProjectId).containsExactly(FIRST_PROJECT_ID, SECOND_PROJECT_ID);
        assertThat(projects).extracting(WorkspacePrefetchProjectDto::getTaskMedia).containsOnlyNulls();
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
        assertThat(workspacePrefetchDto.getProjects()).isEmpty();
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

    private void stubWorkspaceWideSections(List<String> projectIds, List<String> notebookIds) {
        WorkspaceActivityFilterRequest workspaceActivityFilterRequest = new WorkspaceActivityFilterRequest();
        TaskFilterRequest assignedTaskFilterRequest = new TaskFilterRequest();
        NoteFilterRequest draftNoteFilterRequest = new NoteFilterRequest();
        CurrentAccountProjectMembershipsResponse projectMemberships = buildMemberships(projectIds);
        NotebookListingResponse notebooks = buildNotebookPage(notebookIds);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveManager.retrieveWorkspaceProjects(WORKSPACE_ID)).thenReturn(workspaceProjects);
        when(projectMemberManager.retrieveMemberships(WORKSPACE_ID)).thenReturn(projectMemberships);
        when(workspacePrefetchRequestConverter.mapActivityFilter(WORKSPACE_ID)).thenReturn(workspaceActivityFilterRequest);
        when(workspaceActivityFilterManager.filterActivities(workspaceActivityFilterRequest)).thenReturn(workspaceActivities);
        when(workspacePrefetchRequestConverter.mapAssignedTaskFilter(WORKSPACE_ID, ACCOUNT_ID)).thenReturn(assignedTaskFilterRequest);
        when(taskListingManager.filterTasks(assignedTaskFilterRequest)).thenReturn(assignedTasks);
        when(topicListingManager.retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(WORKSPACE_ID)).thenReturn(topicsOfAccountActiveProjectsGroupedByProjectId);
        when(notificationEventListingManager.retrieveNotificationsWithoutMarkingAsRead(WORKSPACE_ID, 0)).thenReturn(notifications);
        when(notificationEventListingManager.retrieveUnreadNotificationCount(WORKSPACE_ID)).thenReturn(unreadNotificationCount);
        when(calendarMemberManager.retrieveMemberCalendars(WORKSPACE_ID)).thenReturn(calendarMemberships);
        when(workspaceMediaManager.retrieveLimits(WORKSPACE_ID)).thenReturn(workspaceMediaLimits);
        when(notebookListingManager.listWorkspaceNotebooks(WORKSPACE_ID, 0)).thenReturn(notebooks);
        when(workspacePrefetchRequestConverter.mapNoteFilter(eq(WORKSPACE_ID), isNull())).thenReturn(draftNoteFilterRequest);
        when(noteFilterManager.filter(draftNoteFilterRequest)).thenReturn(draftNotes);
    }

    private void stubProjectSections(String projectId) {
        TaskFilterRequest projectTaskFilterRequest = new TaskFilterRequest();
        when(workspacePrefetchRequestConverter.mapProjectTaskFilter(WORKSPACE_ID, projectId)).thenReturn(projectTaskFilterRequest);
        when(taskListingManager.filterTasks(projectTaskFilterRequest)).thenReturn(new TaskListingPaginatedResponse());
        when(projectWorkflowStatusManager.retrieveAllFromProject(projectId)).thenReturn(new ProjectWorkflowStatusListingResponse());
        when(projectMemberManager.retrieveProjectMembers(projectId, 0)).thenReturn(new ProjectMemberListingResponse());
        when(topicListingManager.searchProjectTopics(projectId, "")).thenReturn(new TopicSearchResponse());
        when(taskCustomFieldManager.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(projectId)).thenReturn(new TaskCustomFieldListingResponse());
    }

    private WorkspacePrefetchRequest buildRequest(List<WorkspacePrefetchTimespanRequest> timespans, List<WorkspacePrefetchMaterialFilterRequest> materialFilters, Integer projectLimit, boolean includeProjectTaskMedia) {
        WorkspacePrefetchRequest request = new WorkspacePrefetchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setCalendarTimespans(timespans);
        request.setMaterialFilters(materialFilters);
        request.setProjectLimit(projectLimit);
        request.setIncludeProjectTaskMedia(includeProjectTaskMedia);
        return request;
    }

    private CurrentAccountProjectMembershipsResponse buildMemberships(List<String> projectIds) {
        List<CurrentAccountProjectMembershipDto> memberships = projectIds.stream()
                .map(this::buildMembership)
                .toList();
        CurrentAccountProjectMembershipsResponse projectMembershipsResponse = new CurrentAccountProjectMembershipsResponse();
        projectMembershipsResponse.setCurrentAccountProjectMembershipDtoList(memberships);
        return projectMembershipsResponse;
    }

    private CurrentAccountProjectMembershipDto buildMembership(String projectId) {
        CurrentAccountProjectMembershipDto membership = new CurrentAccountProjectMembershipDto();
        membership.setProjectId(projectId);
        return membership;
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
