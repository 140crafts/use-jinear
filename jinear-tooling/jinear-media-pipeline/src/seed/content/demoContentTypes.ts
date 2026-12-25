import type {NotebookVisibilityType, TaskCustomFieldType, ProjectWorkflowStateGroup} from "@jinear-core/types";
import type {PersonRole} from "../scenario";
import type {DemoDay} from "./demoDays";

export type DemoProject = "company" | "product" | "marketing";

export interface DemoWorkflowStatus {
    project: DemoProject;
    name: string;
    group: ProjectWorkflowStateGroup;
}

export interface DemoTopic {
    key: string;
    project: DemoProject;
    createdBy: PersonRole;
    name: string;
    tag: string;
    color: string;
}

export interface DemoBoard {
    key: string;
    project: DemoProject;
    createdBy: PersonRole;
    title: string;
    due: DemoDay;
    color: string;
}

export interface DemoCustomFieldOption {
    key: string;
    label: string;
    color: string;
}

export interface DemoCustomField {
    key: string;
    project?: DemoProject;
    createdBy: PersonRole;
    name: string;
    description: string;
    fieldType: TaskCustomFieldType;
    allowMultipleValues?: boolean;
    showOnCard?: boolean;
    options?: DemoCustomFieldOption[];
}

export interface DemoFieldValue {
    field: string;
    options?: string[];
    number?: number;
    people?: PersonRole[];
}

export interface DemoChecklist {
    by: PersonRole;
    title: string;
    items: {label: string; done?: boolean}[];
}

export interface DemoComment {
    by: PersonRole;
    html: string;
}

export interface DemoTask {
    key: string;
    project: DemoProject;
    createdBy: PersonRole;
    title: string;
    status: string;
    assignee?: PersonRole;
    collaborators?: PersonRole[];
    topic?: string;
    board?: string;
    parent?: string;
    start?: DemoDay;
    due?: DemoDay;
    description?: string;
    fields?: DemoFieldValue[];
    checklist?: DemoChecklist;
    comments?: DemoComment[];
    remindBeforeDue?: boolean;
    attachments?: string[];
}

export interface DemoNotebook {
    key: string;
    createdBy: PersonRole;
    title: string;
    description: string;
    visibility: NotebookVisibilityType;
}

export interface DemoNoteTag {
    key: string;
    notebook: string;
    name: string;
    color: string;
}

export interface DemoNote {
    key: string;
    notebook: string;
    parent?: string;
    createdBy: PersonRole;
    title: string;
    html: string;
    tags?: string[];
}

export interface DemoFolder {
    key: string;
    parent?: string;
    createdBy: PersonRole;
    name: string;
    color: string;
}

export interface DemoWorkspaceFile {
    file: string;
    folder?: string;
    createdBy: PersonRole;
}

export interface DemoContent {
    workflowStatuses: DemoWorkflowStatus[];
    topics: DemoTopic[];
    boards: DemoBoard[];
    customFields: DemoCustomField[];
    tasks: DemoTask[];
    notebooks: DemoNotebook[];
    noteTags: DemoNoteTag[];
    notes: DemoNote[];
    folders: DemoFolder[];
    workspaceFiles: DemoWorkspaceFile[];
}
