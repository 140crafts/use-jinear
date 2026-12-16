package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpNoteEditConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteFilterManager;
import co.jinear.core.manager.note.NoteOperationManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNoteMoveView;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.request.note.NoteMoveRequest;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MoveNoteToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "ws-1";
    private static final String NOTE_ID = "note-1";
    private static final String MOVED_URL = "https://app.jinear.co/acme/notebook/nb-2/note/note-1";

    @Mock
    private NoteOperationManager noteOperationManager;

    @Mock
    private NoteFilterManager noteFilterManager;

    private MoveNoteTool moveNoteTool;

    @BeforeEach
    void setUp() {
        moveNoteTool = new MoveNoteTool(noteOperationManager, noteFilterManager, new McpNoteEditConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_notes_write_scope() {
        McpToolDefinition definition = moveNoteTool.definition();

        assertThat(definition.getName()).isEqualTo("move_note");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_return_the_link_to_the_note_at_its_new_place() {
        NotePaginatedResponse response = response(List.of(note(MOVED_URL)));
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1", "notebookId": "nb-2"}
                """);

        McpToolResult result = moveNoteTool.call(context, arguments);

        InOrder order = inOrder(noteOperationManager, noteFilterManager);
        order.verify(noteOperationManager).changeNotebook(WORKSPACE_ID, NOTE_ID, "nb-2");
        order.verify(noteOperationManager).move(eq(WORKSPACE_ID), any(NoteMoveRequest.class));
        ArgumentCaptor<NoteFilterRequest> requestCaptor = ArgumentCaptor.forClass(NoteFilterRequest.class);
        order.verify(noteFilterManager).filter(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getNoteId()).isEqualTo(NOTE_ID);
        McpNoteMoveView view = (McpNoteMoveView) result.getStructuredContent();
        assertThat(view.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(view.getUrl()).isEqualTo(MOVED_URL);
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_only_change_the_parent_when_no_notebook_is_given() {
        NotePaginatedResponse response = response(List.of(note(MOVED_URL)));
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1", "parentNoteId": "parent-1"}
                """);

        moveNoteTool.call(context, arguments);

        verify(noteOperationManager, never()).changeNotebook(anyString(), anyString(), anyString());
        ArgumentCaptor<NoteMoveRequest> moveCaptor = ArgumentCaptor.forClass(NoteMoveRequest.class);
        verify(noteOperationManager).move(eq(WORKSPACE_ID), moveCaptor.capture());
        assertThat(moveCaptor.getValue().getNoteId()).isEqualTo(NOTE_ID);
        assertThat(moveCaptor.getValue().getParentNoteId()).isEqualTo("parent-1");
    }

    @Test
    void should_return_no_link_when_the_moved_note_is_no_longer_visible() {
        NotePaginatedResponse response = response(List.of());
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1"}
                """);

        McpToolResult result = moveNoteTool.call(context, arguments);

        McpNoteMoveView view = (McpNoteMoveView) result.getStructuredContent();
        assertThat(view.getUrl()).isNull();
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_note_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "notebookId": "nb-2"}
                """);

        assertThatThrownBy(() -> moveNoteTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("noteId");
                });

        verifyNoInteractions(noteOperationManager, noteFilterManager);
    }

    private NoteDto note(String url) {
        NoteDto note = new NoteDto();
        note.setNoteId(NOTE_ID);
        note.setUrl(url);
        return note;
    }

    private NotePaginatedResponse response(List<NoteDto> notes) {
        PageImpl<NoteDto> page = new PageImpl<>(notes, PageRequest.of(0, 50), notes.size());
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(page));
        return response;
    }
}
