package co.jinear.core.service.note;

import co.jinear.core.model.dto.note.NoteDto;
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
public class NoteActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeNoteInitializedActivity(String performedBy, String performedBySessionId, NoteDto noteDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteDto);
        vo.setType(WorkspaceActivityType.NOTE_INITIALIZED);
        vo.setNewState(noteDto.getTitle());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNoteTitleChangedActivity(String performedBy, String performedBySessionId, NoteDto noteDtoBeforeChange, String newTitle) {
        if (Objects.equals(noteDtoBeforeChange.getTitle(), newTitle)) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteDtoBeforeChange);
        vo.setType(WorkspaceActivityType.NOTE_TITLE_CHANGED);
        vo.setOldState(noteDtoBeforeChange.getTitle());
        vo.setNewState(newTitle);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNoteNotebookChangedActivity(String performedBy, String performedBySessionId, NoteDto noteDtoBeforeChange, String newNotebookId) {
        if (Objects.equals(noteDtoBeforeChange.getNotebookId(), newNotebookId)) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteDtoBeforeChange);
        vo.setType(WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED);
        vo.setNotebookId(newNotebookId);
        vo.setOldState(noteDtoBeforeChange.getNotebookId());
        vo.setNewState(newNotebookId);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNoteParentNoteChangedActivity(String performedBy, String performedBySessionId, NoteDto noteDtoBeforeChange, String newParentNoteId) {
        if (Objects.equals(noteDtoBeforeChange.getParentNoteId(), newParentNoteId)) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteDtoBeforeChange);
        vo.setType(WorkspaceActivityType.NOTE_PARENT_NOTE_CHANGED);
        vo.setOldState(noteDtoBeforeChange.getParentNoteId());
        vo.setNewState(newParentNoteId);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNoteDeletedActivity(String performedBy, String performedBySessionId, NoteDto noteDtoBeforeDelete) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, noteDtoBeforeDelete);
        vo.setType(WorkspaceActivityType.NOTE_DELETED);
        vo.setOldState(noteDtoBeforeDelete.getTitle());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, NoteDto noteDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(noteDto.getWorkspaceId())
                .notebookId(noteDto.getNotebookId())
                .noteId(noteDto.getNoteId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(noteDto.getNoteId())
                .build();
    }
}
