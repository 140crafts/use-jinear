package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.vo.note.NoteFilterVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NoteFilterRequestToVoConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String PARENT_NOTE_ID = "note-parent";
    private static final String NOTE_ID = "note-1";

    private NoteFilterRequestToVoConverter noteFilterRequestToVoConverter;

    @BeforeEach
    void setUp() {
        noteFilterRequestToVoConverter = Mappers.getMapper(NoteFilterRequestToVoConverter.class);
    }

    @Test
    void should_map_root_notes_of_a_notebook() {
        NoteFilterRequest noteFilterRequest = buildRequest(NOTEBOOK_ID, null, null);

        NoteFilterVo noteFilterVo = noteFilterRequestToVoConverter.map(noteFilterRequest, ACCOUNT_ID);

        assertThat(noteFilterVo.getPage()).isEqualTo(3);
        assertThat(noteFilterVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(noteFilterVo.getNotebookId()).isEqualTo(NOTEBOOK_ID);
        assertThat(noteFilterVo.getParentNoteId()).isNull();
        assertThat(noteFilterVo.getNoteId()).isNull();
        assertThat(noteFilterVo.getOwnerId()).isNull();
        assertThat(noteFilterVo.isNotebookIdIsNull()).isFalse();
        assertThat(noteFilterVo.isParentNoteIdIsNull()).isTrue();
    }

    @Test
    void should_map_children_of_a_parent_note() {
        NoteFilterRequest noteFilterRequest = buildRequest(NOTEBOOK_ID, PARENT_NOTE_ID, null);

        NoteFilterVo noteFilterVo = noteFilterRequestToVoConverter.map(noteFilterRequest, ACCOUNT_ID);

        assertThat(noteFilterVo.getParentNoteId()).isEqualTo(PARENT_NOTE_ID);
        assertThat(noteFilterVo.getOwnerId()).isNull();
        assertThat(noteFilterVo.isNotebookIdIsNull()).isFalse();
        assertThat(noteFilterVo.isParentNoteIdIsNull()).isFalse();
    }

    @Test
    void should_limit_root_drafts_to_the_current_account() {
        NoteFilterRequest noteFilterRequest = buildRequest(null, null, null);

        NoteFilterVo noteFilterVo = noteFilterRequestToVoConverter.map(noteFilterRequest, ACCOUNT_ID);

        assertThat(noteFilterVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(noteFilterVo.isNotebookIdIsNull()).isTrue();
        assertThat(noteFilterVo.isParentNoteIdIsNull()).isTrue();
    }

    @Test
    void should_limit_child_drafts_to_the_current_account() {
        NoteFilterRequest noteFilterRequest = buildRequest(null, PARENT_NOTE_ID, null);

        NoteFilterVo noteFilterVo = noteFilterRequestToVoConverter.map(noteFilterRequest, ACCOUNT_ID);

        assertThat(noteFilterVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(noteFilterVo.isNotebookIdIsNull()).isTrue();
        assertThat(noteFilterVo.isParentNoteIdIsNull()).isFalse();
    }

    @Test
    void should_not_limit_parent_note_when_retrieving_an_exact_note() {
        NoteFilterRequest noteFilterRequest = buildRequest(NOTEBOOK_ID, null, NOTE_ID);

        NoteFilterVo noteFilterVo = noteFilterRequestToVoConverter.map(noteFilterRequest, ACCOUNT_ID);

        assertThat(noteFilterVo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(noteFilterVo.getOwnerId()).isNull();
        assertThat(noteFilterVo.isNotebookIdIsNull()).isFalse();
        assertThat(noteFilterVo.isParentNoteIdIsNull()).isFalse();
    }

    private NoteFilterRequest buildRequest(String notebookId, String parentNoteId, String noteId) {
        NoteFilterRequest noteFilterRequest = new NoteFilterRequest();
        noteFilterRequest.setPage(3);
        noteFilterRequest.setWorkspaceId(WORKSPACE_ID);
        noteFilterRequest.setNotebookId(notebookId);
        noteFilterRequest.setParentNoteId(parentNoteId);
        noteFilterRequest.setNoteId(noteId);
        return noteFilterRequest;
    }
}
