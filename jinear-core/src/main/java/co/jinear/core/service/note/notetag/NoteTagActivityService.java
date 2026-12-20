package co.jinear.core.service.note.notetag;

import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteTagActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeNoteTagInitializedActivity(String performedBy, String performedBySessionId, NoteTagDto noteTagDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteTagDto);
        vo.setType(WorkspaceActivityType.NOTE_TAG_INITIALIZED);
        vo.setNewState(noteTagDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNoteTagNameAndColorChangedActivities(String performedBy, String performedBySessionId, NoteTagDto noteTagDtoBeforeUpdate, NoteTagDto noteTagDtoAfterUpdate) {
        initializeNoteTagNameChangedActivity(performedBy, performedBySessionId, noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);
        initializeNoteTagColorChangedActivity(performedBy, performedBySessionId, noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);
    }

    public void initializeNoteTagDeletedActivity(String performedBy, String performedBySessionId, NoteTagDto noteTagDtoBeforeDelete) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteTagDtoBeforeDelete);
        vo.setType(WorkspaceActivityType.NOTE_TAG_DELETED);
        vo.setOldState(noteTagDtoBeforeDelete.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNoteTagAssignedActivity(String performedBy, String performedBySessionId, NoteDto noteDto, String noteTagId) {
        WorkspaceActivityCreateVo vo = buildAssignmentActivity(performedBy, performedBySessionId, noteDto, noteTagId);
        vo.setType(WorkspaceActivityType.NOTE_TAG_ASSIGNED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNoteTagUnassignedActivity(String performedBy, String performedBySessionId, NoteDto noteDto, String noteTagId) {
        WorkspaceActivityCreateVo vo = buildAssignmentActivity(performedBy, performedBySessionId, noteDto, noteTagId);
        vo.setType(WorkspaceActivityType.NOTE_TAG_UNASSIGNED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeNoteTagNameChangedActivity(String performedBy, String performedBySessionId, NoteTagDto noteTagDtoBeforeUpdate, NoteTagDto noteTagDtoAfterUpdate) {
        if (Objects.equals(noteTagDtoBeforeUpdate.getName(), noteTagDtoAfterUpdate.getName())) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteTagDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.NOTE_TAG_NAME_CHANGED);
        vo.setOldState(noteTagDtoBeforeUpdate.getName());
        vo.setNewState(noteTagDtoAfterUpdate.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeNoteTagColorChangedActivity(String performedBy, String performedBySessionId, NoteTagDto noteTagDtoBeforeUpdate, NoteTagDto noteTagDtoAfterUpdate) {
        if (Objects.equals(noteTagDtoBeforeUpdate.getColor(), noteTagDtoAfterUpdate.getColor())) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteTagDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.NOTE_TAG_COLOR_CHANGED);
        vo.setOldState(noteTagDtoBeforeUpdate.getColor());
        vo.setNewState(noteTagDtoAfterUpdate.getColor());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, NoteTagDto noteTagDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(noteTagDto.getWorkspaceId())
                .notebookId(noteTagDto.getNotebookId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(noteTagDto.getNoteTagId())
                .build();
    }

    private WorkspaceActivityCreateVo buildAssignmentActivity(String performedBy, String performedBySessionId, NoteDto noteDto, String noteTagId) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(noteDto.getWorkspaceId())
                .notebookId(noteDto.getNotebookId())
                .noteId(noteDto.getNoteId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(noteTagId)
                .build();
    }
}
