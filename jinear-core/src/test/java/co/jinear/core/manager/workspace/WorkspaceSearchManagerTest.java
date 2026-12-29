package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.material.MaterialListingManager;
import co.jinear.core.manager.note.NoteSearchManager;
import co.jinear.core.manager.task.TaskSearchManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceSearchDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceSearchType;
import co.jinear.core.model.request.material.MaterialTextSearchRequest;
import co.jinear.core.model.request.note.NoteSearchRequest;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.request.workspace.WorkspaceSearchRequest;
import co.jinear.core.model.response.material.MaterialPaginatedResponse;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.response.task.TaskSearchResponse;
import co.jinear.core.model.response.workspace.WorkspaceSearchResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceSearchManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "ws-1";
    private static final String QUERY = "launch plan";
    private static final String PROJECT_ID = "project-eng";
    private static final String TASK_ID = "task-1";
    private static final String NOTE_ID = "note-1";
    private static final String MATERIAL_ID = "material-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TaskSearchManager taskSearchManager;
    @Mock
    private NoteSearchManager noteSearchManager;
    @Mock
    private MaterialListingManager materialListingManager;

    private WorkspaceSearchManager workspaceSearchManager;

    @BeforeEach
    void setUp() {
        workspaceSearchManager = new WorkspaceSearchManager(
                sessionInfoService,
                workspaceValidator,
                taskSearchManager,
                noteSearchManager,
                materialListingManager
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_return_tasks_notes_and_materials_in_one_response() {
        WorkspaceSearchRequest request = buildRequest();
        stubTaskSearch();
        stubNoteSearch();
        stubMaterialSearch();

        WorkspaceSearchResponse response = workspaceSearchManager.search(request, 0);

        WorkspaceSearchDto workspaceSearchDto = response.getWorkspaceSearchDto();
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        assertThat(workspaceSearchDto.getTasks().getContent()).extracting(TaskDto::getTaskId).containsExactly(TASK_ID);
        assertThat(workspaceSearchDto.getNotes().getContent()).extracting(NoteDto::getNoteId).containsExactly(NOTE_ID);
        assertThat(workspaceSearchDto.getMaterials().getContent()).extracting(MaterialDto::getMaterialId).containsExactly(MATERIAL_ID);
    }

    @Test
    void should_pass_query_projects_and_page_to_each_search() {
        WorkspaceSearchRequest request = buildRequest();
        stubTaskSearch();
        stubNoteSearch();
        stubMaterialSearch();

        workspaceSearchManager.search(request, 2);

        ArgumentCaptor<TaskSearchRequest> taskRequestCaptor = ArgumentCaptor.forClass(TaskSearchRequest.class);
        ArgumentCaptor<NoteSearchRequest> noteRequestCaptor = ArgumentCaptor.forClass(NoteSearchRequest.class);
        ArgumentCaptor<MaterialTextSearchRequest> materialRequestCaptor = ArgumentCaptor.forClass(MaterialTextSearchRequest.class);
        verify(taskSearchManager).searchTask(taskRequestCaptor.capture(), eq(2));
        verify(noteSearchManager).searchNotes(eq(WORKSPACE_ID), noteRequestCaptor.capture(), eq(2));
        verify(materialListingManager).searchText(eq(WORKSPACE_ID), materialRequestCaptor.capture(), eq(2));
        TaskSearchRequest taskSearchRequest = taskRequestCaptor.getValue();
        NoteSearchRequest noteSearchRequest = noteRequestCaptor.getValue();
        MaterialTextSearchRequest materialTextSearchRequest = materialRequestCaptor.getValue();
        assertThat(taskSearchRequest.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskSearchRequest.getQuery()).isEqualTo(QUERY);
        assertThat(taskSearchRequest.getProjectIdList()).containsExactly(PROJECT_ID);
        assertThat(noteSearchRequest.getQuery()).isEqualTo(QUERY);
        assertThat(noteSearchRequest.getNotebookId()).isNull();
        assertThat(materialTextSearchRequest.getQuery()).isEqualTo(QUERY);
        assertThat(materialTextSearchRequest.getMaterialType()).isNull();
    }

    @Test
    void should_search_only_requested_type_at_requested_page() {
        WorkspaceSearchRequest request = buildRequest();
        request.setTypes(List.of(WorkspaceSearchType.MATERIAL));
        stubMaterialSearch();

        WorkspaceSearchResponse response = workspaceSearchManager.search(request, 2);

        WorkspaceSearchDto workspaceSearchDto = response.getWorkspaceSearchDto();
        verify(materialListingManager).searchText(eq(WORKSPACE_ID), any(MaterialTextSearchRequest.class), eq(2));
        verifyNoInteractions(taskSearchManager, noteSearchManager);
        assertThat(workspaceSearchDto.getTasks()).isNull();
        assertThat(workspaceSearchDto.getNotes()).isNull();
        assertThat(workspaceSearchDto.getMaterials().getContent()).extracting(MaterialDto::getMaterialId).containsExactly(MATERIAL_ID);
    }

    @Test
    void should_search_two_types_when_two_are_requested() {
        WorkspaceSearchRequest request = buildRequest();
        request.setTypes(List.of(WorkspaceSearchType.NOTE, WorkspaceSearchType.TASK));
        stubTaskSearch();
        stubNoteSearch();

        WorkspaceSearchResponse response = workspaceSearchManager.search(request, 0);

        WorkspaceSearchDto workspaceSearchDto = response.getWorkspaceSearchDto();
        verifyNoInteractions(materialListingManager);
        assertThat(workspaceSearchDto.getTasks()).isNotNull();
        assertThat(workspaceSearchDto.getNotes()).isNotNull();
        assertThat(workspaceSearchDto.getMaterials()).isNull();
    }

    @Test
    void should_search_everything_when_type_list_is_empty() {
        WorkspaceSearchRequest request = buildRequest();
        request.setTypes(List.of());
        stubTaskSearch();
        stubNoteSearch();
        stubMaterialSearch();

        WorkspaceSearchResponse response = workspaceSearchManager.search(request, 0);

        WorkspaceSearchDto workspaceSearchDto = response.getWorkspaceSearchDto();
        assertThat(workspaceSearchDto.getTasks()).isNotNull();
        assertThat(workspaceSearchDto.getNotes()).isNotNull();
        assertThat(workspaceSearchDto.getMaterials()).isNotNull();
    }

    @Test
    void should_search_nothing_without_workspace_access() {
        WorkspaceSearchRequest request = buildRequest();
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceSearchManager.search(request, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskSearchManager, noteSearchManager, materialListingManager);
    }

    private WorkspaceSearchRequest buildRequest() {
        WorkspaceSearchRequest request = new WorkspaceSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setQuery(QUERY);
        request.setProjectIdList(List.of(PROJECT_ID));
        return request;
    }

    private void stubTaskSearch() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        PageImpl<TaskDto> taskPage = new PageImpl<>(List.of(taskDto));
        TaskSearchResponse taskSearchResponse = new TaskSearchResponse();
        taskSearchResponse.setResult(new PageDto<>(taskPage));
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), anyInt())).thenReturn(taskSearchResponse);
    }

    private void stubNoteSearch() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        PageImpl<NoteDto> notePage = new PageImpl<>(List.of(noteDto));
        NotePaginatedResponse notePaginatedResponse = new NotePaginatedResponse();
        notePaginatedResponse.setNoteDtoPageDto(new PageDto<>(notePage));
        when(noteSearchManager.searchNotes(anyString(), any(NoteSearchRequest.class), anyInt())).thenReturn(notePaginatedResponse);
    }

    private void stubMaterialSearch() {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        PageImpl<MaterialDto> materialPage = new PageImpl<>(List.of(materialDto));
        MaterialPaginatedResponse materialPaginatedResponse = new MaterialPaginatedResponse();
        materialPaginatedResponse.setMaterialDtoPageDto(new PageDto<>(materialPage));
        when(materialListingManager.searchText(anyString(), any(MaterialTextSearchRequest.class), anyInt())).thenReturn(materialPaginatedResponse);
    }
}
