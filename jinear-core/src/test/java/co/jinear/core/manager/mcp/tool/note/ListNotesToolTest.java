package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteSearchManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNoteView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.request.note.NoteListRequest;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListNotesToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "ws-1";

    @Mock
    private NoteSearchManager noteSearchManager;

    private ListNotesTool listNotesTool;

    @BeforeEach
    void setUp() {
        listNotesTool = new ListNotesTool(noteSearchManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_notes_read_scope() {
        McpToolDefinition definition = listNotesTool.definition();

        assertThat(definition.getName()).isEqualTo("list_notes");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_whole_workspace_without_filters() {
        NotePaginatedResponse response = response("note-2", "Draft");
        when(noteSearchManager.listNotes(anyString(), any(NoteListRequest.class), anyInt())).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1"}
                """);

        McpToolResult result = listNotesTool.call(context, arguments);

        ArgumentCaptor<NoteListRequest> requestCaptor = ArgumentCaptor.forClass(NoteListRequest.class);
        verify(noteSearchManager).listNotes(eq(WORKSPACE_ID), requestCaptor.capture(), eq(0));
        assertThat(requestCaptor.getValue().getNotebookId()).isNull();
        assertThat(requestCaptor.getValue().getParentNoteId()).isNull();
        McpPageView<McpNoteView> view = (McpPageView<McpNoteView>) result.getStructuredContent();
        assertThat(view.getItems()).extracting(McpNoteView::getTitle).containsExactly("Draft");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_pass_the_filters_and_the_page_on() {
        NotePaginatedResponse response = response("note-3", "Child");
        when(noteSearchManager.listNotes(anyString(), any(NoteListRequest.class), anyInt())).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "notebookId": "nb-1", "parentNoteId": "parent-1", "page": 1}
                """);

        listNotesTool.call(context, arguments);

        ArgumentCaptor<NoteListRequest> requestCaptor = ArgumentCaptor.forClass(NoteListRequest.class);
        verify(noteSearchManager).listNotes(eq(WORKSPACE_ID), requestCaptor.capture(), eq(1));
        assertThat(requestCaptor.getValue().getNotebookId()).isEqualTo("nb-1");
        assertThat(requestCaptor.getValue().getParentNoteId()).isEqualTo("parent-1");
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listNotesTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(noteSearchManager);
    }

    private NotePaginatedResponse response(String noteId, String title) {
        NoteDto note = new NoteDto();
        note.setNoteId(noteId);
        note.setTitle(title);
        PageImpl<NoteDto> page = new PageImpl<>(List.of(note), PageRequest.of(0, 50), 1);
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(page));
        return response;
    }
}
