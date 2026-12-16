package co.jinear.core.converter.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.note.NoteAppendPosition;
import co.jinear.core.model.mcp.input.McpAppendToNoteInput;
import co.jinear.core.model.mcp.input.McpCreateNoteInput;
import co.jinear.core.model.mcp.input.McpMoveNoteInput;
import co.jinear.core.model.mcp.input.McpReplaceInNoteInput;
import co.jinear.core.model.mcp.input.McpUpdateNoteTitleInput;
import co.jinear.core.model.request.note.NoteMoveRequest;
import co.jinear.core.model.vo.note.NoteCreateVo;
import co.jinear.core.model.vo.note.NoteEditVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class McpNoteEditConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTE_ID = "note-1";

    private McpNoteEditConverter mcpNoteEditConverter;

    @BeforeEach
    void setUp() {
        mcpNoteEditConverter = new McpNoteEditConverter();
    }

    @Test
    void should_copy_every_field_into_the_create_vo() {
        McpCreateNoteInput input = new McpCreateNoteInput();
        input.setWorkspaceId(WORKSPACE_ID);
        input.setNotebookId("notebook-1");
        input.setParentNoteId("parent-1");
        input.setTitle("Plan");
        input.setBody("<p>Body</p>");

        NoteCreateVo vo = mcpNoteEditConverter.create(input);

        assertThat(vo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(vo.getNotebookId()).isEqualTo("notebook-1");
        assertThat(vo.getParentNoteId()).isEqualTo("parent-1");
        assertThat(vo.getTitle()).isEqualTo("Plan");
        assertThat(vo.getBody()).isEqualTo("<p>Body</p>");
    }

    @Test
    void should_build_a_text_replacement_for_the_note() {
        McpReplaceInNoteInput input = new McpReplaceInNoteInput();
        input.setWorkspaceId(WORKSPACE_ID);
        input.setNoteId(NOTE_ID);
        input.setOldText("draft");
        input.setNewText("final");

        NoteEditVo vo = mcpNoteEditConverter.replace(input);

        assertThat(vo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(vo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(vo.getTitle()).isNull();
        assertThat(vo.getBodyChange().apply("<p>a draft plan</p>")).isEqualTo("<p>a final plan</p>");
    }

    @Test
    void should_build_an_append_at_the_given_position() {
        McpAppendToNoteInput input = new McpAppendToNoteInput();
        input.setWorkspaceId(WORKSPACE_ID);
        input.setNoteId(NOTE_ID);
        input.setBody("<p>new</p>");
        input.setPosition(NoteAppendPosition.START);

        NoteEditVo vo = mcpNoteEditConverter.append(input);

        assertThat(vo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(vo.getBodyChange().apply("<p>old</p>")).isEqualTo("<p>new</p><p>old</p>");
    }

    @Test
    void should_set_only_the_title_for_a_title_update() {
        McpUpdateNoteTitleInput input = new McpUpdateNoteTitleInput();
        input.setWorkspaceId(WORKSPACE_ID);
        input.setNoteId(NOTE_ID);
        input.setTitle("New title");

        NoteEditVo vo = mcpNoteEditConverter.updateTitle(input);

        assertThat(vo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(vo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(vo.getTitle()).isEqualTo("New title");
        assertThat(vo.getBodyChange()).isNull();
    }

    @Test
    void should_carry_the_note_and_its_new_parent_into_the_move_request() {
        McpMoveNoteInput input = new McpMoveNoteInput();
        input.setWorkspaceId(WORKSPACE_ID);
        input.setNoteId(NOTE_ID);
        input.setNotebookId("notebook-2");
        input.setParentNoteId("parent-2");

        NoteMoveRequest request = mcpNoteEditConverter.move(input);

        assertThat(request.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(request.getParentNoteId()).isEqualTo("parent-2");
    }
}
