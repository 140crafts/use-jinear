package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpNoteEditConverter;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteContentManager;
import co.jinear.core.model.dto.note.NoteEditResultDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNoteEditEnvelopeView;
import co.jinear.core.model.mcp.view.McpNoteEditView;
import co.jinear.core.model.vo.note.NoteEditVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UpdateNoteTitleToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTE_ID = "note-1";

    @Mock
    private NoteContentManager noteContentManager;

    private UpdateNoteTitleTool updateNoteTitleTool;

    @BeforeEach
    void setUp() {
        updateNoteTitleTool = new UpdateNoteTitleTool(noteContentManager, new McpNoteEditConverter(), new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_notes_write_scope() {
        McpToolDefinition definition = updateNoteTitleTool.definition();

        assertThat(definition.getName()).isEqualTo("update_note_title");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_send_only_the_new_title_without_a_body_change() {
        NoteEditResultDto editResult = new NoteEditResultDto();
        editResult.setNoteId(NOTE_ID);
        editResult.setChanged(true);
        when(noteContentManager.edit(any(NoteEditVo.class))).thenReturn(editResult);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","noteId":"note-1","title":"Release plan"}
                """);

        McpToolResult result = updateNoteTitleTool.call(context, arguments);

        ArgumentCaptor<NoteEditVo> voCaptor = ArgumentCaptor.forClass(NoteEditVo.class);
        verify(noteContentManager).edit(voCaptor.capture());
        NoteEditVo vo = voCaptor.getValue();
        assertThat(vo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(vo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(vo.getTitle()).isEqualTo("Release plan");
        assertThat(vo.getBodyChange()).isNull();
        McpNoteEditView edit = ((McpNoteEditEnvelopeView) result.getStructuredContent()).getEdit();
        assertThat(edit.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(edit.getChanged()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_title_is_blank() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","noteId":"note-1","title":"  "}
                """);

        assertThatThrownBy(() -> updateNoteTitleTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("title");
                });

        verifyNoInteractions(noteContentManager);
    }
}
