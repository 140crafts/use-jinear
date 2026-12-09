package co.jinear.core.manager.mcp.tool.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.note.NoteOperationManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNoteAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class DeleteNoteToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTE_ID = "note-1";

    @Mock
    private NoteOperationManager noteOperationManager;

    private DeleteNoteTool deleteNoteTool;

    @BeforeEach
    void setUp() {
        deleteNoteTool = new DeleteNoteTool(noteOperationManager);
    }

    @Test
    void should_declare_a_destructive_tool_that_needs_the_notes_write_scope() {
        McpToolDefinition definition = deleteNoteTool.definition();

        assertThat(definition.getName()).isEqualTo("delete_note");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_WRITE);
        assertThat(definition.getAnnotations().isDestructiveHint()).isTrue();
    }

    @Test
    void should_delete_note_and_acknowledge_it() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","noteId":"note-1"}
                """);

        McpToolResult result = deleteNoteTool.call(context, arguments);

        verify(noteOperationManager).delete(WORKSPACE_ID, NOTE_ID);
        McpNoteAcknowledgementView view = (McpNoteAcknowledgementView) result.getStructuredContent();
        assertThat(view.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(view.getOk()).isTrue();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"noteId":"note-1"}
                """);

        assertThatThrownBy(() -> deleteNoteTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(noteOperationManager);
    }
}
