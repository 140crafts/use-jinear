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
    //task stuff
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
    //task-board-entry
    TASK_BOARD_ENTRY_INIT(WorkspaceActivityDomain.TASK_BOARD),
    TASK_BOARD_ENTRY_REMOVED(WorkspaceActivityDomain.TASK_BOARD),
    TASK_BOARD_ENTRY_ORDER_CHANGE(WorkspaceActivityDomain.TASK_BOARD),
    TASK_UPDATE_CUSTOM_FIELD(WorkspaceActivityDomain.TASK);

    private final WorkspaceActivityDomain domain;
}
