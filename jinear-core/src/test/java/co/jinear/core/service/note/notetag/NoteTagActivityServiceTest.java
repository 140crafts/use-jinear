package co.jinear.core.service.note.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class NoteTagActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String NOTE_ID = "note-1";
    private static final String NOTE_TAG_ID = "note-tag-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private NoteTagActivityService noteTagActivityService;

    @BeforeEach
    void setUp() {
        noteTagActivityService = new NoteTagActivityService(workspaceActivityService);
    }

    @Test
    void should_create_note_tag_initialized_activity_with_name_as_new_state() {
        NoteTagDto noteTagDto = buildNoteTag("urgent", "F76707");

        noteTagActivityService.initializeNoteTagInitializedActivity(PERFORMED_BY, SESSION_ID, noteTagDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteTagActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_TAG_INITIALIZED, null, null, "urgent");
    }

    @Test
    void should_create_one_activity_for_each_of_name_and_color_when_both_change() {
        NoteTagDto noteTagDtoBeforeUpdate = buildNoteTag("urgent", "F76707");
        NoteTagDto noteTagDtoAfterUpdate = buildNoteTag("critical", "C92A2A");

        noteTagActivityService.initializeNoteTagNameAndColorChangedActivities(PERFORMED_BY, SESSION_ID, noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);

        verify(workspaceActivityService, times(2)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        List<WorkspaceActivityCreateVo> workspaceActivityCreateVos = workspaceActivityCreateVoCaptor.getAllValues();
        WorkspaceActivityCreateVo nameChangedActivity = workspaceActivityCreateVos.getFirst();
        WorkspaceActivityCreateVo colorChangedActivity = workspaceActivityCreateVos.getLast();
        assertNoteTagActivity(nameChangedActivity, WorkspaceActivityType.NOTE_TAG_NAME_CHANGED, null, "urgent", "critical");
        assertNoteTagActivity(colorChangedActivity, WorkspaceActivityType.NOTE_TAG_COLOR_CHANGED, null, "F76707", "C92A2A");
    }

    @Test
    void should_create_only_color_changed_activity_when_only_color_changes() {
        NoteTagDto noteTagDtoBeforeUpdate = buildNoteTag("urgent", "F76707");
        NoteTagDto noteTagDtoAfterUpdate = buildNoteTag("urgent", "C92A2A");

        noteTagActivityService.initializeNoteTagNameAndColorChangedActivities(PERFORMED_BY, SESSION_ID, noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteTagActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_TAG_COLOR_CHANGED, null, "F76707", "C92A2A");
    }

    @Test
    void should_not_create_any_activity_when_update_changes_nothing() {
        NoteTagDto noteTagDtoBeforeUpdate = buildNoteTag("urgent", "F76707");
        NoteTagDto noteTagDtoAfterUpdate = buildNoteTag("urgent", "F76707");

        noteTagActivityService.initializeNoteTagNameAndColorChangedActivities(PERFORMED_BY, SESSION_ID, noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_note_tag_deleted_activity_with_name_as_old_state() {
        NoteTagDto noteTagDtoBeforeDelete = buildNoteTag("urgent", "F76707");

        noteTagActivityService.initializeNoteTagDeletedActivity(PERFORMED_BY, SESSION_ID, noteTagDtoBeforeDelete);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteTagActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_TAG_DELETED, null, "urgent", null);
    }

    @Test
    void should_create_note_tag_assigned_activity_on_the_note_related_to_the_tag() {
        NoteDto noteDto = buildNote();

        noteTagActivityService.initializeNoteTagAssignedActivity(PERFORMED_BY, SESSION_ID, noteDto, NOTE_TAG_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteTagActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_TAG_ASSIGNED, NOTE_ID, null, null);
    }

    @Test
    void should_create_note_tag_unassigned_activity_on_the_note_related_to_the_tag() {
        NoteDto noteDto = buildNote();

        noteTagActivityService.initializeNoteTagUnassignedActivity(PERFORMED_BY, SESSION_ID, noteDto, NOTE_TAG_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNoteTagActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTE_TAG_UNASSIGNED, NOTE_ID, null, null);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertNoteTagActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String noteId, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getNotebookId()).isEqualTo(NOTEBOOK_ID);
        assertThat(workspaceActivityCreateVo.getNoteId()).isEqualTo(noteId);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(NOTE_TAG_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getProjectId()).isNull();
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
    }

    private NoteTagDto buildNoteTag(String name, String color) {
        NoteTagDto noteTagDto = new NoteTagDto();
        noteTagDto.setNoteTagId(NOTE_TAG_ID);
        noteTagDto.setNotebookId(NOTEBOOK_ID);
        noteTagDto.setWorkspaceId(WORKSPACE_ID);
        noteTagDto.setName(name);
        noteTagDto.setColor(color);
        return noteTagDto;
    }

    private NoteDto buildNote() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setNotebookId(NOTEBOOK_ID);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        return noteDto;
    }
}
