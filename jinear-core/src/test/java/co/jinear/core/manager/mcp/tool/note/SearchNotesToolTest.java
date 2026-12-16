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
import co.jinear.core.model.request.note.NoteSearchRequest;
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

class SearchNotesToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "ws-1";

    @Mock
    private NoteSearchManager noteSearchManager;

    private SearchNotesTool searchNotesTool;

    @BeforeEach
    void setUp() {
        searchNotesTool = new SearchNotesTool(noteSearchManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_notes_read_scope() {
        McpToolDefinition definition = searchNotesTool.definition();

        assertThat(definition.getName()).isEqualTo("search_notes");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_send_the_query_to_the_full_text_search_with_its_filters() {
        NotePaginatedResponse response = response("note-1", "Release plan");
        when(noteSearchManager.searchNotes(anyString(), any(NoteSearchRequest.class), anyInt())).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "query": "release pla", "notebookId": "nb-1", "parentNoteId": "parent-1", "page": 2}
                """);

        McpToolResult result = searchNotesTool.call(context, arguments);

        ArgumentCaptor<NoteSearchRequest> requestCaptor = ArgumentCaptor.forClass(NoteSearchRequest.class);
        verify(noteSearchManager).searchNotes(eq(WORKSPACE_ID), requestCaptor.capture(), eq(2));
        NoteSearchRequest request = requestCaptor.getValue();
        assertThat(request.getQuery()).isEqualTo("release pla");
        assertThat(request.getNotebookId()).isEqualTo("nb-1");
        assertThat(request.getParentNoteId()).isEqualTo("parent-1");
        McpPageView<McpNoteView> view = (McpPageView<McpNoteView>) result.getStructuredContent();
        assertThat(view.getItems()).extracting(McpNoteView::getTitle).containsExactly("Release plan");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_query_is_blank() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "query": "  "}
                """);

        assertThatThrownBy(() -> searchNotesTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("query");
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
