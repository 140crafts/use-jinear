package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteContentManager;
import co.jinear.core.manager.note.NoteFilterManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNoteDetailView;
import co.jinear.core.model.mcp.view.McpNoteEnvelopeView;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GetNoteToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTE_ID = "note-1";

    @Mock
    private NoteFilterManager noteFilterManager;

    @Mock
    private NoteContentManager noteContentManager;

    private GetNoteTool getNoteTool;

    @BeforeEach
    void setUp() {
        getNoteTool = new GetNoteTool(noteFilterManager, noteContentManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_notes_read_scope() {
        McpToolDefinition definition = getNoteTool.definition();

        assertThat(definition.getName()).isEqualTo("get_note");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_return_the_visible_note_with_its_body() {
        NoteDto note = new NoteDto();
        note.setNoteId(NOTE_ID);
        note.setNotebookId("notebook-1");
        note.setWorkspaceId(WORKSPACE_ID);
        note.setTitle("Release plan");
        note.setUrl("https://app.jinear.test/jinear-it/notes/note-1");
        note.setOwnerId("account-1");
        NotePaginatedResponse response = notes(List.of(note));
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        NoteContentDto content = new NoteContentDto();
        content.setTitle("Release plan");
        content.setHtml("<p>steps</p>");
        when(noteContentManager.retrieve(note)).thenReturn(content);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","noteId":"note-1"}
                """);

        McpToolResult result = getNoteTool.call(context, arguments);

        ArgumentCaptor<NoteFilterRequest> requestCaptor = ArgumentCaptor.forClass(NoteFilterRequest.class);
        verify(noteFilterManager).filter(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(requestCaptor.getValue().getNoteId()).isEqualTo(NOTE_ID);
        McpNoteDetailView view = ((McpNoteEnvelopeView) result.getStructuredContent()).getNote();
        assertThat(view.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(view.getNotebookId()).isEqualTo("notebook-1");
        assertThat(view.getTitle()).isEqualTo("Release plan");
        assertThat(view.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/notes/note-1");
        assertThat(view.getOwnerId()).isEqualTo("account-1");
        assertThat(view.getBody()).isEqualTo("<p>steps</p>");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_return_error_when_the_note_is_not_visible() {
        NotePaginatedResponse response = notes(List.of());
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","noteId":"note-1"}
                """);

        McpToolResult result = getNoteTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.note.not-visible");
        verifyNoInteractions(noteContentManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_note_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        assertThatThrownBy(() -> getNoteTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("noteId");
                });

        verifyNoInteractions(noteFilterManager, noteContentManager);
    }

    private NotePaginatedResponse notes(List<NoteDto> notes) {
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(new PageImpl<>(notes)));
        return response;
    }
}
