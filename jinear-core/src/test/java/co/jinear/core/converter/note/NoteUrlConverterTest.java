package co.jinear.core.converter.note;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.Workspace;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoteUrlConverterTest extends BaseTest {

    private static final String NOTE_TEMPLATE = "https://app.jinear.co/{workspaceName}/notebook/{notebookId}/note/{noteId}";
    private static final String TASK_TEMPLATE = "https://app.jinear.co/{workspaceName}/task/{taskTag}";
    private static final String NOTEBOOK_NOTE_URL = "https://app.jinear.co/acme/notebook/nb-1/note/note-1";

    private FeProperties feProperties;
    private NoteUrlConverter noteUrlConverter;

    @BeforeEach
    void setUp() {
        feProperties = new FeProperties();
        noteUrlConverter = new NoteUrlConverter(feProperties);
    }

    @Test
    void should_link_a_notebook_note_to_its_notebook() {
        feProperties.setNoteUrl(NOTE_TEMPLATE);
        Note note = buildNote("nb-1", "acme");
        NoteDto noteDto = new NoteDto();

        noteUrlConverter.fillUrl(note, noteDto);

        assertThat(noteDto.getUrl()).isEqualTo(NOTEBOOK_NOTE_URL);
    }

    @Test
    void should_link_a_draft_to_the_drafts_notebook() {
        feProperties.setNoteUrl(NOTE_TEMPLATE);
        Note note = buildNote(null, "acme");
        NoteDto noteDto = new NoteDto();

        noteUrlConverter.fillUrl(note, noteDto);

        assertThat(noteDto.getUrl()).isEqualTo("https://app.jinear.co/acme/notebook/drafts/note/note-1");
    }

    @Test
    void should_give_no_url_without_a_workspace_username() {
        feProperties.setNoteUrl(NOTE_TEMPLATE);
        Note note = buildNote("nb-1", null);
        NoteDto noteDto = new NoteDto();

        noteUrlConverter.fillUrl(note, noteDto);

        assertThat(noteDto.getUrl()).isNull();
    }

    @Test
    void should_derive_the_link_from_the_task_template_without_a_note_template() {
        feProperties.setNoteUrl("");
        feProperties.setTaskUrl(TASK_TEMPLATE);
        Note note = buildNote("nb-1", "acme");
        NoteDto noteDto = new NoteDto();

        noteUrlConverter.fillUrl(note, noteDto);

        assertThat(noteDto.getUrl()).isEqualTo(NOTEBOOK_NOTE_URL);
    }

    @Test
    void should_give_no_url_for_a_task_template_of_another_shape() {
        feProperties.setNoteUrl("");
        feProperties.setTaskUrl("https://app.jinear.co/tasks?tag={taskTag}");
        Note note = buildNote("nb-1", "acme");
        NoteDto noteDto = new NoteDto();

        noteUrlConverter.fillUrl(note, noteDto);

        assertThat(noteDto.getUrl()).isNull();
    }

    @Test
    void should_give_no_url_without_any_template() {
        feProperties.setNoteUrl("");
        feProperties.setTaskUrl(null);
        Note note = buildNote("nb-1", "acme");
        NoteDto noteDto = new NoteDto();

        noteUrlConverter.fillUrl(note, noteDto);

        assertThat(noteDto.getUrl()).isNull();
    }

    @Test
    void should_build_note_url_from_its_parts() {
        feProperties.setNoteUrl(NOTE_TEMPLATE);

        String url = noteUrlConverter.noteUrl("acme", "nb-1", "note-1");

        assertThat(url).isEqualTo(NOTEBOOK_NOTE_URL);
    }

    @Test
    void should_give_no_url_for_a_blank_workspace_username() {
        feProperties.setNoteUrl(NOTE_TEMPLATE);

        String url = noteUrlConverter.noteUrl(" ", "nb-1", "note-1");

        assertThat(url).isNull();
    }

    private Note buildNote(String notebookId, String workspaceUsername) {
        Note note = new Note();
        note.setNoteId("note-1");
        note.setNotebookId(notebookId);
        Username username = new Username();
        username.setUsername(workspaceUsername);
        Workspace workspace = new Workspace();
        workspace.setUsername(username);
        note.setWorkspace(workspace);
        return note;
    }
}
