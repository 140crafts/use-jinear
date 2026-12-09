package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.material.MaterialListingManager;
import co.jinear.core.manager.note.NoteSearchManager;
import co.jinear.core.manager.task.TaskSearchManager;
import co.jinear.core.manager.workspace.WorkspaceSearchManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.response.material.MaterialPaginatedResponse;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.response.task.TaskSearchResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WorkspaceSearchControllerTest extends BaseTest {

    private static final String SEARCH_URL = "/v1/workspace/search";
    private static final String WORKSPACE_ID = "ws-1";
    private static final String ACCOUNT_ID = "account-1";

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

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        WorkspaceSearchManager workspaceSearchManager = new WorkspaceSearchManager(
                sessionInfoService,
                workspaceValidator,
                taskSearchManager,
                noteSearchManager,
                materialListingManager
        );
        WorkspaceSearchController workspaceSearchController = new WorkspaceSearchController(workspaceSearchManager);
        mockMvc = MockMvcBuilders.standaloneSetup(workspaceSearchController).build();
    }

    @Test
    void should_wrap_the_sections_in_data() throws Exception {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSearchManager.searchTask(any(), anyInt())).thenReturn(buildTaskResponse());
        when(noteSearchManager.searchNotes(anyString(), any(), anyInt())).thenReturn(buildNoteResponse());
        when(materialListingManager.searchText(anyString(), any(), anyInt())).thenReturn(buildMaterialResponse());

        mockMvc.perform(post(SEARCH_URL).param("page", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaceId\":\"ws-1\",\"query\":\"launch\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tasks.content[0].taskId").value("task-1"))
                .andExpect(jsonPath("$.data.notes.content[0].noteId").value("note-1"))
                .andExpect(jsonPath("$.data.materials.content[0].materialId").value("material-1"));

        verify(taskSearchManager).searchTask(any(), eq(1));
    }

    @Test
    void should_return_null_for_the_sections_not_requested() throws Exception {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(materialListingManager.searchText(anyString(), any(), anyInt())).thenReturn(buildMaterialResponse());

        mockMvc.perform(post(SEARCH_URL).param("page", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaceId\":\"ws-1\",\"query\":\"launch\",\"types\":[\"MATERIAL\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tasks").value(nullValue()))
                .andExpect(jsonPath("$.data.notes").value(nullValue()))
                .andExpect(jsonPath("$.data.materials.content[0].materialId").value("material-1"));

        verify(materialListingManager).searchText(eq(WORKSPACE_ID), any(), eq(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"workspaceId\":\"ws-1\",\"query\":\"launch\",\"types\":[\"PROJECT\"]}",
            "{\"workspaceId\":\"ws-1\",\"query\":\"launch\",\"types\":[null]}"
    })
    void should_refuse_an_unknown_or_null_type(String body) throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(workspaceValidator, taskSearchManager, noteSearchManager, materialListingManager);
    }

    @Test
    void should_refuse_a_blank_query() throws Exception {
        mockMvc.perform(post(SEARCH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaceId\":\"ws-1\",\"query\":\" \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(workspaceValidator, taskSearchManager);
    }

    private TaskSearchResponse buildTaskResponse() {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        TaskSearchResponse response = new TaskSearchResponse();
        response.setResult(new PageDto<>(new PageImpl<>(List.of(task))));
        return response;
    }

    private NotePaginatedResponse buildNoteResponse() {
        NoteDto note = new NoteDto();
        note.setNoteId("note-1");
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(new PageImpl<>(List.of(note))));
        return response;
    }

    private MaterialPaginatedResponse buildMaterialResponse() {
        MaterialDto material = new MaterialDto();
        material.setMaterialId("material-1");
        MaterialPaginatedResponse response = new MaterialPaginatedResponse();
        response.setMaterialDtoPageDto(new PageDto<>(new PageImpl<>(List.of(material))));
        return response;
    }
}
