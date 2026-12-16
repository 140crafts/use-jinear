package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteFilterManager;
import co.jinear.core.manager.richtext.RichTextVersionManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDetailDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNoteVersionDetailView;
import co.jinear.core.model.mcp.view.McpNoteVersionEnvelopeView;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.response.richtext.RichTextVersionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GetNoteVersionToolTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";

    @Mock
    private NoteFilterManager noteFilterManager;

    @Mock
    private RichTextVersionManager richTextVersionManager;

    private GetNoteVersionTool getNoteVersionTool;

    @BeforeEach
    void setUp() {
        getNoteVersionTool = new GetNoteVersionTool(noteFilterManager, richTextVersionManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_notes_read_scope() {
        McpToolDefinition definition = getNoteVersionTool.definition();

        assertThat(definition.getName()).isEqualTo("get_note_version");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_read_one_version_with_its_title_and_body() {
        NoteDto note = new NoteDto();
        note.setNoteId("note-1");
        note.setRichTextId(RICH_TEXT_ID);
        NotePaginatedResponse notesResponse = notes(List.of(note));
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(notesResponse);
        RichTextVersionResponse versionResponse = new RichTextVersionResponse();
        versionResponse.setRichTextVersionDetailDto(detail());
        when(richTextVersionManager.retrieveVersion(RICH_TEXT_ID, "version-1")).thenReturn(versionResponse);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1", "versionId": "version-1"}
                """);

        McpToolResult result = getNoteVersionTool.call(context, arguments);

        McpNoteVersionDetailView view = ((McpNoteVersionEnvelopeView) result.getStructuredContent()).getVersion();
        assertThat(view.getVersionId()).isEqualTo("version-1");
        assertThat(view.getEditorUsername()).isEqualTo("cagdas");
        assertThat(view.getTitle()).isEqualTo("Old title");
        assertThat(view.getBody()).isEqualTo("<p>old</p>");
        assertThat(context.getWorkspaceId()).isEqualTo("ws-1");
    }

    @Test
    void should_return_error_and_read_no_version_when_the_note_is_not_visible() {
        NotePaginatedResponse notesResponse = notes(List.of());
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(notesResponse);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1", "versionId": "version-1"}
                """);

        McpToolResult result = getNoteVersionTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.note.not-visible");
        verify(richTextVersionManager, never()).retrieveVersion(anyString(), anyString());
    }

    @Test
    void should_throw_mcp_tool_exception_when_version_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1"}
                """);

        assertThatThrownBy(() -> getNoteVersionTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("versionId");
                });

        verifyNoInteractions(noteFilterManager, richTextVersionManager);
    }

    private NotePaginatedResponse notes(List<NoteDto> notes) {
        PageImpl<NoteDto> page = new PageImpl<>(notes, PageRequest.of(0, 50), notes.size());
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(page));
        return response;
    }

    private RichTextVersionDetailDto detail() {
        PlainAccountProfileDto account = new PlainAccountProfileDto();
        account.setUsername("cagdas");
        RichTextVersionDetailDto detail = new RichTextVersionDetailDto();
        detail.setRichTextVersionId("version-1");
        detail.setRichTextId(RICH_TEXT_ID);
        detail.setAccountId("account-1");
        detail.setAccount(account);
        detail.setCreatedDate(new Date());
        detail.setTitle("Old title");
        detail.setHtml("<p>old</p>");
        return detail;
    }
}
