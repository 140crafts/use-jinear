package co.jinear.core.service.note.notebook;

import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotebookActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeNotebookInitializedActivity(String performedBy, String performedBySessionId, NotebookDto notebookDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, notebookDto);
        vo.setType(WorkspaceActivityType.NOTEBOOK_INITIALIZED);
        vo.setNewState(notebookDto.getTitle());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNotebookTitleDescriptionAndVisibilityChangedActivities(String performedBy, String performedBySessionId, NotebookDto notebookDtoBeforeUpdate, NotebookDto notebookDtoAfterUpdate) {
        initializeNotebookTitleChangedActivity(performedBy, performedBySessionId, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);
        initializeNotebookDescriptionChangedActivity(performedBy, performedBySessionId, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);
        initializeNotebookVisibilityChangedActivity(performedBy, performedBySessionId, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);
    }

    public void initializeNotebookDeletedActivity(String performedBy, String performedBySessionId, NotebookDto notebookDtoBeforeDelete) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, notebookDtoBeforeDelete);
        vo.setType(WorkspaceActivityType.NOTEBOOK_DELETED);
        vo.setOldState(notebookDtoBeforeDelete.getTitle());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNotebookMemberAddedActivity(String performedBy, String performedBySessionId, String workspaceId, String notebookId, String memberAccountId) {
        WorkspaceActivityCreateVo vo = buildMemberActivity(performedBy, performedBySessionId, workspaceId, notebookId, memberAccountId);
        vo.setType(WorkspaceActivityType.NOTEBOOK_MEMBER_ADDED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeNotebookMemberRemovedActivity(String performedBy, String performedBySessionId, String workspaceId, String notebookId, String memberAccountId) {
        WorkspaceActivityCreateVo vo = buildMemberActivity(performedBy, performedBySessionId, workspaceId, notebookId, memberAccountId);
        vo.setType(WorkspaceActivityType.NOTEBOOK_MEMBER_REMOVED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeNotebookTitleChangedActivity(String performedBy, String performedBySessionId, NotebookDto notebookDtoBeforeUpdate, NotebookDto notebookDtoAfterUpdate) {
        if (Objects.equals(notebookDtoBeforeUpdate.getTitle(), notebookDtoAfterUpdate.getTitle())) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, notebookDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.NOTEBOOK_TITLE_CHANGED);
        vo.setOldState(notebookDtoBeforeUpdate.getTitle());
        vo.setNewState(notebookDtoAfterUpdate.getTitle());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeNotebookDescriptionChangedActivity(String performedBy, String performedBySessionId, NotebookDto notebookDtoBeforeUpdate, NotebookDto notebookDtoAfterUpdate) {
        if (Objects.equals(notebookDtoBeforeUpdate.getDescription(), notebookDtoAfterUpdate.getDescription())) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, notebookDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.NOTEBOOK_DESCRIPTION_CHANGED);
        vo.setOldState(notebookDtoBeforeUpdate.getDescription());
        vo.setNewState(notebookDtoAfterUpdate.getDescription());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeNotebookVisibilityChangedActivity(String performedBy, String performedBySessionId, NotebookDto notebookDtoBeforeUpdate, NotebookDto notebookDtoAfterUpdate) {
        if (Objects.equals(notebookDtoBeforeUpdate.getVisibility(), notebookDtoAfterUpdate.getVisibility())) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, notebookDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.NOTEBOOK_VISIBILITY_CHANGED);
        Optional.of(notebookDtoBeforeUpdate).map(NotebookDto::getVisibility).map(NotebookVisibilityType::name).ifPresent(vo::setOldState);
        Optional.of(notebookDtoAfterUpdate).map(NotebookDto::getVisibility).map(NotebookVisibilityType::name).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, NotebookDto notebookDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(notebookDto.getWorkspaceId())
                .notebookId(notebookDto.getNotebookId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(notebookDto.getNotebookId())
                .build();
    }

    private WorkspaceActivityCreateVo buildMemberActivity(String performedBy, String performedBySessionId, String workspaceId, String notebookId, String memberAccountId) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(workspaceId)
                .notebookId(notebookId)
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(memberAccountId)
                .build();
    }
}
