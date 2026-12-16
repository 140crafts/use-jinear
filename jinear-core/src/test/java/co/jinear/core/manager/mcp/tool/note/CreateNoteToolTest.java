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
import co.jinear.core.model.vo.note.NoteCreateVo;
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

class CreateNoteToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTE_URL = "https://app.jinear.test/jinear-it/notes/note-1";

    @Mock
    private NoteContentManager noteContentManager;

    private CreateNoteTool createNoteTool;

    @BeforeEach
    void setUp() {
        createNoteTool = new CreateNoteTool(noteContentManager, new McpNoteEditConverter(), new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_notes_write_scope() {
        McpToolDefinition definition = createNoteTool.definition();

        assertThat(definition.getName()).isEqualTo("create_note");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.NOTES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isFalse();
    }

    @Test
    void should_create_note_with_its_place_and_body_and_return_its_link() {
        NoteEditResultDto editResult = new NoteEditResultDto();
        editResult.setNoteId("note-1");
        editResult.setUrl(NOTE_URL);
        editResult.setChanged(true);
        when(noteContentManager.create(any(NoteCreateVo.class))).thenReturn(editResult);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","title":"Release plan","body":"<p>steps</p>",
                 "notebookId":"notebook-1","parentNoteId":"parent-1"}
                """);

        McpToolResult result = createNoteTool.call(context, arguments);

        ArgumentCaptor<NoteCreateVo> voCaptor = ArgumentCaptor.forClass(NoteCreateVo.class);
        verify(noteContentManager).create(voCaptor.capture());
        NoteCreateVo vo = voCaptor.getValue();
        assertThat(vo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(vo.getNotebookId()).isEqualTo("notebook-1");
        assertThat(vo.getParentNoteId()).isEqualTo("parent-1");
        assertThat(vo.getTitle()).isEqualTo("Release plan");
        assertThat(vo.getBody()).isEqualTo("<p>steps</p>");
        McpNoteEditView edit = ((McpNoteEditEnvelopeView) result.getStructuredContent()).getEdit();
        assertThat(edit.getNoteId()).isEqualTo("note-1");
        assertThat(edit.getUrl()).isEqualTo(NOTE_URL);
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_create_a_draft_without_notebook_parent_or_body() {
        NoteEditResultDto editResult = new NoteEditResultDto();
        editResult.setNoteId("note-1");
        when(noteContentManager.create(any(NoteCreateVo.class))).thenReturn(editResult);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","title":"Idea"}
                """);

        createNoteTool.call(context, arguments);

        ArgumentCaptor<NoteCreateVo> voCaptor = ArgumentCaptor.forClass(NoteCreateVo.class);
        verify(noteContentManager).create(voCaptor.capture());
        NoteCreateVo vo = voCaptor.getValue();
        assertThat(vo.getNotebookId()).isNull();
        assertThat(vo.getParentNoteId()).isNull();
        assertThat(vo.getBody()).isNull();
    }

    @Test
    void should_throw_mcp_tool_exception_when_title_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","body":"<p>steps</p>"}
                """);

        assertThatThrownBy(() -> createNoteTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("title");
                });

        verifyNoInteractions(noteContentManager);
    }
}
