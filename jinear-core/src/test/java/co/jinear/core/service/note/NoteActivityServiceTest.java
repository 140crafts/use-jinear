package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class NoteActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String TARGET_NOTEBOOK_ID = "notebook-2";
    private static final String NOTE_ID = "note-1";
    private static final String PARENT_NOTE_ID = "note-parent";
    private static final String NEW_PARENT_NOTE_ID = "note-new-parent";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private NoteActivityService noteActivityService;

    @BeforeEach
    void setUp() {
        noteActivityService = new NoteActivityService(workspaceActivityService);
    }

    @Test
    void should_create_note_initialized_activity_with_title_as_new_state() {
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        noteDto.setTitle("Roadmap");

        noteActivityService.initializeNoteInitializedActivity(PERFORMED_BY, SESSION_ID, noteDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_INITIALIZED, NOTEBOOK_ID, null, "Roadmap");
    }

    @Test
    void should_create_note_initialized_activity_without_notebook_when_note_is_a_draft() {
        NoteDto noteDto = buildNote(null);
        noteDto.setTitle("Draft");

        noteActivityService.initializeNoteInitializedActivity(PERFORMED_BY, SESSION_ID, noteDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_INITIALIZED, null, null, "Draft");
    }

    @Test
    void should_create_note_title_changed_activity_with_old_and_new_title() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);
        noteDtoBeforeChange.setTitle("Old title");

        noteActivityService.initializeNoteTitleChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, "New title");

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_TITLE_CHANGED, NOTEBOOK_ID, "Old title", "New title");
    }

    @Test
    void should_not_create_note_title_changed_activity_when_title_is_the_same() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);
        noteDtoBeforeChange.setTitle("Roadmap");

        noteActivityService.initializeNoteTitleChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, "Roadmap");

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_note_notebook_changed_activity_in_the_new_notebook_with_old_and_new_notebook_ids() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);

        noteActivityService.initializeNoteNotebookChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, TARGET_NOTEBOOK_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED, TARGET_NOTEBOOK_ID, NOTEBOOK_ID, TARGET_NOTEBOOK_ID);
    }

    @Test
    void should_create_note_notebook_changed_activity_without_old_state_when_a_draft_is_moved_into_a_notebook() {
        NoteDto noteDtoBeforeChange = buildNote(null);

        noteActivityService.initializeNoteNotebookChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, TARGET_NOTEBOOK_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED, TARGET_NOTEBOOK_ID, null, TARGET_NOTEBOOK_ID);
    }

    @Test
    void should_not_create_note_notebook_changed_activity_when_notebook_is_the_same() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);

        noteActivityService.initializeNoteNotebookChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, NOTEBOOK_ID);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_note_parent_note_changed_activity_with_old_and_new_parent_note_ids() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);
        noteDtoBeforeChange.setParentNoteId(PARENT_NOTE_ID);

        noteActivityService.initializeNoteParentNoteChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, NEW_PARENT_NOTE_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_PARENT_NOTE_CHANGED, NOTEBOOK_ID, PARENT_NOTE_ID, NEW_PARENT_NOTE_ID);
    }

    @Test
    void should_create_note_parent_note_changed_activity_without_new_state_when_note_is_moved_to_the_notebook_root() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);
        noteDtoBeforeChange.setParentNoteId(PARENT_NOTE_ID);

        noteActivityService.initializeNoteParentNoteChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, null);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_PARENT_NOTE_CHANGED, NOTEBOOK_ID, PARENT_NOTE_ID, null);
    }

    @Test
    void should_not_create_note_parent_note_changed_activity_when_parent_note_is_the_same() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);
        noteDtoBeforeChange.setParentNoteId(PARENT_NOTE_ID);

        noteActivityService.initializeNoteParentNoteChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, PARENT_NOTE_ID);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_not_create_note_parent_note_changed_activity_when_root_note_is_moved_to_the_notebook_root() {
        NoteDto noteDtoBeforeChange = buildNote(NOTEBOOK_ID);

        noteActivityService.initializeNoteParentNoteChangedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeChange, null);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_note_deleted_activity_with_title_as_old_state() {
        NoteDto noteDtoBeforeDelete = buildNote(NOTEBOOK_ID);
        noteDtoBeforeDelete.setTitle("Roadmap");

        noteActivityService.initializeNoteDeletedActivity(PERFORMED_BY, SESSION_ID, noteDtoBeforeDelete);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_DELETED, NOTEBOOK_ID, "Roadmap", null);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertNoteActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String notebookId, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getNotebookId()).isEqualTo(notebookId);
        assertThat(workspaceActivityCreateVo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(NOTE_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getProjectId()).isNull();
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
    }

    private NoteDto buildNote(String notebookId) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        noteDto.setNotebookId(notebookId);
        return noteDto;
    }
}
