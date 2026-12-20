package co.jinear.core.model.enumtype.workspace;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum WorkspaceActivityType {
    MEMBER_JOIN(WorkspaceActivityDomain.MEMBER),
    MEMBER_LEFT(WorkspaceActivityDomain.MEMBER),
    MEMBER_REMOVED(WorkspaceActivityDomain.MEMBER),
    MEMBER_REQUESTED_ACCESS(WorkspaceActivityDomain.MEMBER),
    TASK_INITIALIZED(WorkspaceActivityDomain.TASK),
    TASK_CLOSED(WorkspaceActivityDomain.TASK),
    EDIT_TASK_TITLE(WorkspaceActivityDomain.TASK),
    EDIT_TASK_DESC(WorkspaceActivityDomain.TASK),
    TASK_UPDATE_TOPIC(WorkspaceActivityDomain.TASK),
    TASK_UPDATE_WORKFLOW_STATUS(WorkspaceActivityDomain.TASK),
    TASK_CHANGE_ASSIGNEE(WorkspaceActivityDomain.TASK),
    TASK_CHANGE_ASSIGNED_DATE(WorkspaceActivityDomain.TASK),
    TASK_CHANGE_DUE_DATE(WorkspaceActivityDomain.TASK),
    TASK_CHANGE_COLLABORATOR_LIST(WorkspaceActivityDomain.TASK),
    TASK_NEW_COMMENT(WorkspaceActivityDomain.TASK),
    RELATION_INITIALIZED(WorkspaceActivityDomain.TASK),
    RELATION_REMOVED(WorkspaceActivityDomain.TASK),
    CHECKLIST_INITIALIZED(WorkspaceActivityDomain.TASK),
    CHECKLIST_REMOVED(WorkspaceActivityDomain.TASK),
    CHECKLIST_TITLE_CHANGED(WorkspaceActivityDomain.TASK),
    CHECKLIST_ITEM_CHECKED_STATUS_CHANGED(WorkspaceActivityDomain.TASK),
    CHECKLIST_ITEM_LABEL_CHANGED(WorkspaceActivityDomain.TASK),
    CHECKLIST_ITEM_REMOVED(WorkspaceActivityDomain.TASK),
    CHECKLIST_ITEM_INITIALIZED(WorkspaceActivityDomain.TASK),
    ATTACHMENT_ADDED(WorkspaceActivityDomain.TASK),
    ATTACHMENT_DELETED(WorkspaceActivityDomain.TASK),
    TASK_PROJECT_ASSIGNMENT_UPDATE(WorkspaceActivityDomain.TASK),
    TASK_MILESTONE_ASSIGNMENT_UPDATE(WorkspaceActivityDomain.TASK),
    TASK_BOARD_ENTRY_INIT(WorkspaceActivityDomain.TASK_BOARD),
    TASK_BOARD_ENTRY_REMOVED(WorkspaceActivityDomain.TASK_BOARD),
    TASK_BOARD_ENTRY_ORDER_CHANGE(WorkspaceActivityDomain.TASK_BOARD),
    TASK_UPDATE_CUSTOM_FIELD(WorkspaceActivityDomain.TASK),
    NOTE_INITIALIZED(WorkspaceActivityDomain.NOTE),
    NOTE_TITLE_CHANGED(WorkspaceActivityDomain.NOTE),
    NOTE_NOTEBOOK_CHANGED(WorkspaceActivityDomain.NOTE),
    NOTE_PARENT_NOTE_CHANGED(WorkspaceActivityDomain.NOTE),
    NOTE_DELETED(WorkspaceActivityDomain.NOTE),
    NOTE_TAG_INITIALIZED(WorkspaceActivityDomain.NOTE),
    NOTE_TAG_NAME_CHANGED(WorkspaceActivityDomain.NOTE),
    NOTE_TAG_COLOR_CHANGED(WorkspaceActivityDomain.NOTE),
    NOTE_TAG_DELETED(WorkspaceActivityDomain.NOTE),
    NOTE_TAG_ASSIGNED(WorkspaceActivityDomain.NOTE),
    NOTE_TAG_UNASSIGNED(WorkspaceActivityDomain.NOTE),
    NOTEBOOK_INITIALIZED(WorkspaceActivityDomain.NOTEBOOK),
    NOTEBOOK_TITLE_CHANGED(WorkspaceActivityDomain.NOTEBOOK),
    NOTEBOOK_DESCRIPTION_CHANGED(WorkspaceActivityDomain.NOTEBOOK),
    NOTEBOOK_VISIBILITY_CHANGED(WorkspaceActivityDomain.NOTEBOOK),
    NOTEBOOK_DELETED(WorkspaceActivityDomain.NOTEBOOK),
    NOTEBOOK_MEMBER_ADDED(WorkspaceActivityDomain.NOTEBOOK),
    NOTEBOOK_MEMBER_REMOVED(WorkspaceActivityDomain.NOTEBOOK);

    private final WorkspaceActivityDomain domain;
}
