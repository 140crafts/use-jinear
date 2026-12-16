package co.jinear.core.manager.mcp.tool.compatibility;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpLinkConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.material.MaterialListingManager;
import co.jinear.core.manager.mcp.tool.McpRealCatalog;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteSearchManager;
import co.jinear.core.manager.task.TaskSearchManager;
import co.jinear.core.manager.workspace.WorkspaceManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpSearchHitView;
import co.jinear.core.model.mcp.view.McpSearchResultsView;
import co.jinear.core.model.request.material.MaterialTextSearchRequest;
import co.jinear.core.model.request.note.NoteSearchRequest;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.response.material.MaterialPaginatedResponse;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.response.task.TaskSearchResponse;
import co.jinear.core.model.response.workspace.AccountWorkspacesResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SearchToolTest extends BaseTest {

    private static final String HOME_URL = "https://app.jinear.co";

    @Mock
    private WorkspaceManager workspaceManager;

    @Mock
    private TaskSearchManager taskSearchManager;

    @Mock
    private NoteSearchManager noteSearchManager;

    @Mock
    private MaterialListingManager materialListingManager;

    private SearchTool searchTool;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setHomeUrl(HOME_URL);
        McpLinkConverter mcpLinkConverter = new McpLinkConverter(McpRealCatalog.oauthProperties());
        searchTool = new SearchTool(workspaceManager, taskSearchManager, noteSearchManager, materialListingManager, feProperties, mcpLinkConverter);
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_task_note_and_workspace_read_scopes() {
        McpToolDefinition definition = searchTool.definition();

        assertThat(definition.getName()).isEqualTo("search");
        assertThat(definition.getRequiredScopes()).containsExactlyInAnyOrder(OauthScope.TASKS_READ, OauthScope.NOTES_READ, OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_list_notes_from_the_full_text_search_after_the_tasks() {
        AccountWorkspacesResponse workspaces = workspaces("ws-1");
        TaskSearchResponse tasks = tasks(List.of(task("task-1", "Release task")));
        NotePaginatedResponse notes = notes(note("note-1", "Notes about the release", "https://app.jinear.co/acme/notebook/nb-1/note/note-1"));
        when(workspaceManager.retrieveAccountWorkspacesInternal(McpToolFixtures.ACCOUNT_ID)).thenReturn(workspaces);
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), eq(0))).thenReturn(tasks);
        when(noteSearchManager.searchNotes(eq("ws-1"), any(NoteSearchRequest.class), eq(0))).thenReturn(notes);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"query\": \"release\"}");

        McpToolResult result = searchTool.call(context, arguments);

        ArgumentCaptor<TaskSearchRequest> taskCaptor = ArgumentCaptor.forClass(TaskSearchRequest.class);
        ArgumentCaptor<NoteSearchRequest> noteCaptor = ArgumentCaptor.forClass(NoteSearchRequest.class);
        verify(taskSearchManager).searchTask(taskCaptor.capture(), eq(0));
        verify(noteSearchManager).searchNotes(eq("ws-1"), noteCaptor.capture(), eq(0));
        assertThat(taskCaptor.getValue().getWorkspaceId()).isEqualTo("ws-1");
        assertThat(taskCaptor.getValue().getQuery()).isEqualTo("release");
        assertThat(noteCaptor.getValue().getQuery()).isEqualTo("release");
        McpSearchResultsView view = (McpSearchResultsView) result.getStructuredContent();
        assertThat(view.getResults()).extracting(McpSearchHitView::getId).containsExactly("task:task-1", "note:ws-1:note-1");
        assertThat(view.getResults().get(1).getTitle()).isEqualTo("Notes about the release");
        assertThat(view.getResults().get(1).getUrl()).isEqualTo("https://app.jinear.co/acme/notebook/nb-1/note/note-1");
    }

    @Test
    void should_link_a_note_without_url_to_the_home_page() {
        AccountWorkspacesResponse workspaces = workspaces("ws-1");
        TaskSearchResponse tasks = tasks(List.of());
        NotePaginatedResponse notes = notes(note("note-1", "Untitled", null));
        when(workspaceManager.retrieveAccountWorkspacesInternal(McpToolFixtures.ACCOUNT_ID)).thenReturn(workspaces);
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), eq(0))).thenReturn(tasks);
        when(noteSearchManager.searchNotes(eq("ws-1"), any(NoteSearchRequest.class), eq(0))).thenReturn(notes);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"query\": \"untitled\"}");

        McpToolResult result = searchTool.call(context, arguments);

        McpSearchResultsView view = (McpSearchResultsView) result.getStructuredContent();
        assertThat(view.getResults()).extracting(McpSearchHitView::getUrl).containsExactly(HOME_URL);
    }

    @Test
    void should_list_files_after_the_notes_with_their_download_link() {
        AccountWorkspacesResponse workspaces = workspaces("ws-1");
        TaskSearchResponse tasks = tasks(List.of(task("task-1", "Hamzy task")));
        NotePaginatedResponse notes = notes(note("note-1", "Hamzy notes", "https://app.jinear.co/acme/notebook/nb-1/note/note-1"));
        MaterialPaginatedResponse files = files("file-1", "hamzy.pdf");
        when(workspaceManager.retrieveAccountWorkspacesInternal(McpToolFixtures.ACCOUNT_ID)).thenReturn(workspaces);
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), eq(0))).thenReturn(tasks);
        when(noteSearchManager.searchNotes(eq("ws-1"), any(NoteSearchRequest.class), eq(0))).thenReturn(notes);
        when(materialListingManager.searchText(eq("ws-1"), any(MaterialTextSearchRequest.class), eq(0))).thenReturn(files);
        McpToolContext context = McpToolFixtures.context(OauthScope.FILES_READ.getValue());
        McpToolArguments arguments = McpToolFixtures.arguments("{\"query\": \"hamzy\"}");

        McpToolResult result = searchTool.call(context, arguments);

        ArgumentCaptor<MaterialTextSearchRequest> captor = ArgumentCaptor.forClass(MaterialTextSearchRequest.class);
        verify(materialListingManager).searchText(eq("ws-1"), captor.capture(), eq(0));
        assertThat(captor.getValue().getQuery()).isEqualTo("hamzy");
        assertThat(captor.getValue().getMaterialType()).isEqualTo(MaterialType.FILE);
        McpSearchResultsView view = (McpSearchResultsView) result.getStructuredContent();
        assertThat(view.getResults()).extracting(McpSearchHitView::getId).containsExactly("task:task-1", "note:ws-1:note-1", "file:file-1");
        assertThat(view.getResults().get(2).getTitle()).isEqualTo("hamzy.pdf");
        assertThat(view.getResults().get(2).getUrl()).isEqualTo("https://api.jinear.co/v1/material/media/file-1");
    }

    @Test
    void should_leave_out_files_without_the_files_permission() {
        AccountWorkspacesResponse workspaces = workspaces("ws-1");
        TaskSearchResponse tasks = tasks(List.of(task("task-1", "Hamzy task")));
        NotePaginatedResponse notes = notes(note("note-1", "Hamzy notes", "https://app.jinear.co/acme/notebook/nb-1/note/note-1"));
        when(workspaceManager.retrieveAccountWorkspacesInternal(McpToolFixtures.ACCOUNT_ID)).thenReturn(workspaces);
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), eq(0))).thenReturn(tasks);
        when(noteSearchManager.searchNotes(eq("ws-1"), any(NoteSearchRequest.class), eq(0))).thenReturn(notes);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"query\": \"hamzy\"}");

        McpToolResult result = searchTool.call(context, arguments);

        verifyNoInteractions(materialListingManager);
        McpSearchResultsView view = (McpSearchResultsView) result.getStructuredContent();
        assertThat(view.getResults()).extracting(McpSearchHitView::getId).containsExactly("task:task-1", "note:ws-1:note-1");
    }

    @Test
    void should_skip_a_search_that_fails_and_keep_the_others() {
        AccountWorkspacesResponse workspaces = workspaces("ws-1");
        NotePaginatedResponse notes = notes(note("note-1", "Hamzy notes", "https://app.jinear.co/acme/notebook/nb-1/note/note-1"));
        when(workspaceManager.retrieveAccountWorkspacesInternal(McpToolFixtures.ACCOUNT_ID)).thenReturn(workspaces);
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), eq(0))).thenThrow(new NoAccessException());
        when(noteSearchManager.searchNotes(eq("ws-1"), any(NoteSearchRequest.class), eq(0))).thenReturn(notes);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"query\": \"hamzy\"}");

        McpToolResult result = searchTool.call(context, arguments);

        McpSearchResultsView view = (McpSearchResultsView) result.getStructuredContent();
        assertThat(view.getResults()).extracting(McpSearchHitView::getId).containsExactly("note:ws-1:note-1");
    }

    @Test
    void should_stop_at_twenty_results_and_search_no_further_workspace() {
        AccountWorkspacesResponse workspaces = workspaces("ws-1", "ws-2");
        List<TaskDto> manyTasks = new ArrayList<>();
        for (int index = 0; index < 25; index++) {
            TaskDto task = task("task-" + index, "Task " + index);
            manyTasks.add(task);
        }
        TaskSearchResponse tasks = tasks(manyTasks);
        NotePaginatedResponse notes = notes(note("note-1", "Task notes", null));
        when(workspaceManager.retrieveAccountWorkspacesInternal(McpToolFixtures.ACCOUNT_ID)).thenReturn(workspaces);
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), eq(0))).thenReturn(tasks);
        when(noteSearchManager.searchNotes(eq("ws-1"), any(NoteSearchRequest.class), eq(0))).thenReturn(notes);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"query\": \"task\"}");

        McpToolResult result = searchTool.call(context, arguments);

        McpSearchResultsView view = (McpSearchResultsView) result.getStructuredContent();
        assertThat(view.getResults()).hasSize(20);
        assertThat(view.getResults().getLast().getId()).isEqualTo("task:task-19");
        verify(taskSearchManager).searchTask(any(TaskSearchRequest.class), eq(0));
    }

    @Test
    void should_throw_mcp_tool_exception_when_query_is_blank() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{\"query\": \" \"}");

        assertThatThrownBy(() -> searchTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("query");
                });

        verifyNoInteractions(workspaceManager, taskSearchManager, noteSearchManager, materialListingManager);
    }

    private AccountWorkspacesResponse workspaces(String... workspaceIds) {
        List<DetailedWorkspaceMemberDto> memberships = new ArrayList<>();
        for (String workspaceId : workspaceIds) {
            WorkspaceDto workspace = new WorkspaceDto();
            workspace.setWorkspaceId(workspaceId);
            DetailedWorkspaceMemberDto membership = new DetailedWorkspaceMemberDto();
            membership.setWorkspace(workspace);
            memberships.add(membership);
        }
        AccountWorkspacesResponse response = new AccountWorkspacesResponse();
        response.setWorkspaces(memberships);
        return response;
    }

    private TaskDto task(String taskId, String title) {
        TaskDto task = new TaskDto();
        task.setTaskId(taskId);
        task.setTitle(title);
        return task;
    }

    private TaskSearchResponse tasks(List<TaskDto> tasks) {
        PageImpl<TaskDto> page = new PageImpl<>(tasks);
        TaskSearchResponse response = new TaskSearchResponse();
        response.setResult(new PageDto<>(page));
        return response;
    }

    private NoteDto note(String noteId, String title, String url) {
        NoteDto note = new NoteDto();
        note.setNoteId(noteId);
        note.setTitle(title);
        note.setUrl(url);
        return note;
    }

    private NotePaginatedResponse notes(NoteDto note) {
        PageImpl<NoteDto> page = new PageImpl<>(List.of(note));
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(page));
        return response;
    }

    private MaterialPaginatedResponse files(String materialId, String name) {
        MaterialDto material = new MaterialDto();
        material.setMaterialId(materialId);
        material.setName(name);
        material.setMaterialType(MaterialType.FILE);
        PageImpl<MaterialDto> page = new PageImpl<>(List.of(material));
        MaterialPaginatedResponse response = new MaterialPaginatedResponse();
        response.setMaterialDtoPageDto(new PageDto<>(page));
        return response;
    }
}
