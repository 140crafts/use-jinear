package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.note.TaskLinkingNoteDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TaskLinkingNoteDtoConverterTest extends BaseTest {

    private TaskLinkingNoteDtoConverter taskLinkingNoteDtoConverter;

    @BeforeEach
    void setUp() {
        taskLinkingNoteDtoConverter = Mappers.getMapper(TaskLinkingNoteDtoConverter.class);
    }

    @Test
    void should_map_note_with_its_notebook_title() {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setTitle("Product");
        NoteDto noteDto = buildNote();
        noteDto.setNotebook(notebookDto);

        TaskLinkingNoteDto taskLinkingNoteDto = taskLinkingNoteDtoConverter.convert(noteDto);

        assertThat(taskLinkingNoteDto.getNoteId()).isEqualTo("note-1");
        assertThat(taskLinkingNoteDto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(taskLinkingNoteDto.getNotebookId()).isEqualTo("notebook-1");
        assertThat(taskLinkingNoteDto.getTitle()).isEqualTo("Roadmap");
        assertThat(taskLinkingNoteDto.getNotebookTitle()).isEqualTo("Product");
    }

    @Test
    void should_map_note_without_notebook_to_no_notebook_title() {
        NoteDto noteDto = buildNote();

        TaskLinkingNoteDto taskLinkingNoteDto = taskLinkingNoteDtoConverter.convert(noteDto);

        assertThat(taskLinkingNoteDto.getNoteId()).isEqualTo("note-1");
        assertThat(taskLinkingNoteDto.getNotebookTitle()).isNull();
    }

    private NoteDto buildNote() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId("note-1");
        noteDto.setWorkspaceId("workspace-1");
        noteDto.setNotebookId("notebook-1");
        noteDto.setTitle("Roadmap");
        return noteDto;
    }
}
