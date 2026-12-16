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
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNoteVersionView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.response.richtext.RichTextVersionPaginatedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListNoteVersionsToolTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";

    @Mock
    private NoteFilterManager noteFilterManager;

    @Mock
    private RichTextVersionManager richTextVersionManager;

    private ListNoteVersionsTool listNoteVersionsTool;

    @BeforeEach
    void setUp() {
        listNoteVersionsTool = new ListNoteVersionsTool(noteFilterManager, richTextVersionManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_notes_read_scope() {
        McpToolDefinition definition = listNoteVersionsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_note_versions");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_versions_of_the_note_rich_text_for_the_page() {
        NoteDto note = new NoteDto();
        note.setNoteId("note-1");
        note.setRichTextId(RICH_TEXT_ID);
        NotePaginatedResponse notesResponse = notes(List.of(note));
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(notesResponse);
        RichTextVersionPaginatedResponse versionsResponse = versions(version());
        when(richTextVersionManager.retrieveVersions(RICH_TEXT_ID, 2)).thenReturn(versionsResponse);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1", "page": 2}
                """);

        McpToolResult result = listNoteVersionsTool.call(context, arguments);

        McpNoteVersionView view = ((McpPageView<McpNoteVersionView>) result.getStructuredContent()).getItems().getFirst();
        assertThat(view.getVersionId()).isEqualTo("version-1");
        assertThat(view.getEditorAccountId()).isEqualTo("account-1");
        assertThat(view.getEditorUsername()).isEqualTo("cagdas");
        assertThat(view.getCreatedAt()).isNotNull();
        assertThat(view.getUpdatedAt()).isEqualTo(view.getCreatedAt());
        assertThat(context.getWorkspaceId()).isEqualTo("ws-1");
    }

    @Test
    void should_return_error_and_list_no_versions_when_the_note_is_not_visible() {
        NotePaginatedResponse notesResponse = notes(List.of());
        when(noteFilterManager.filter(any(NoteFilterRequest.class))).thenReturn(notesResponse);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId": "ws-1", "noteId": "note-1"}
                """);

        McpToolResult result = listNoteVersionsTool.call(context, arguments);

        assertThat(result.isError()).isTrue();
        assertThat(result.getText()).isEqualTo("mcp.error.note.not-visible");
        verify(richTextVersionManager, never()).retrieveVersions(anyString(), anyInt());
    }

    private NotePaginatedResponse notes(List<NoteDto> notes) {
        PageImpl<NoteDto> page = new PageImpl<>(notes, PageRequest.of(0, 50), notes.size());
        NotePaginatedResponse response = new NotePaginatedResponse();
        response.setNoteDtoPageDto(new PageDto<>(page));
        return response;
    }

    private RichTextVersionPaginatedResponse versions(RichTextVersionDto version) {
        PageImpl<RichTextVersionDto> page = new PageImpl<>(List.of(version), PageRequest.of(2, 50), 101);
        RichTextVersionPaginatedResponse response = new RichTextVersionPaginatedResponse();
        response.setRichTextVersionDtoPageDto(new PageDto<>(page));
        return response;
    }

    private RichTextVersionDto version() {
        PlainAccountProfileDto account = new PlainAccountProfileDto();
        account.setUsername("cagdas");
        RichTextVersionDto version = new RichTextVersionDto();
        version.setRichTextVersionId("version-1");
        version.setRichTextId(RICH_TEXT_ID);
        version.setAccountId("account-1");
        version.setAccount(account);
        version.setCreatedDate(new Date());
        return version;
    }
}
