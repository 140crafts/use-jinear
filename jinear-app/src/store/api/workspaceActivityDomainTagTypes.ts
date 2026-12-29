import type {WorkspaceActivityDomain} from "@/model/be/jinear-core";
import {tagTypes} from "@/api/api.ts";

const EVERY_TAG_TYPE_BECAUSE_WHAT_THE_ACCOUNT_CAN_SEE_CAN_CHANGE = tagTypes;

const TAG_TYPES_OF_QUERIES_THAT_SHOW_TASKS = [
    "v1/task/from-workspace/{workspaceName}/{taskTag}",
    "v1/task/list/filter",
    "v1/task/search/${workspaceId}",
    "v1/calendar/event/filter",
    "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
    "v1/task-analytics/{workspaceId}/project/{projectId}",
    "v1/workspace/search",
    "v1/workspace/activity/filter"
];

const TAG_TYPES_OF_TASK_DETAILS_AND_NOTIFICATIONS = [
    "v1/task/comment/from-task/{taskId}",
    "v1/task/checklist",
    "v1/task/media/{taskId}",
    "v1/task/media/from-project/{projectId}",
    "v1/task/reminder/job/{taskReminderId}/next",
    "v1/task/{taskId}/subscription",
    "v1/task/{taskId}/subscription/list",
    "v1/notification/event/{workspaceId}",
    "v1/notification/event/{workspaceId}/project/{projectId}",
    "v1/notification/event/{workspaceId}/unread-count",
    "v1/workspace/media/{workspaceId}/limits"
];

const TAG_TYPES_OF_TASK_BOARDS_AND_QUERIES_THAT_SHOW_THEM = [
    "v1/task-board",
    "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
    "v1/task-board/list/related-with-task/{taskId}",
    "v1/task-board/list/{workspaceId}/project/{projectId}",
    "v1/task-board/list/{workspaceId}/project/{projectId}/filter",
    "v1/task-board/list/{workspaceId}/filter",
    "v1/calendar/event/filter",
    "v1/task/list/filter",
    "v1/workspace/activity/filter"
];

const TAG_TYPES_OF_NOTES_AND_NOTE_TAGS = [
    "v1/note/filter",
    "v1/note/linking-task/{taskId}",
    "v1/note/tag/notebook/{notebookId}",
    "v1/workspace/search"
];

const TAG_TYPES_OF_NOTEBOOKS_AND_NOTEBOOK_MEMBERS = [
    "v1/notebook/{notebookId}",
    "v1/notebook/workspace/{workspaceId}",
    "v1/notebook/member/{notebookId}"
];

const TAG_TYPES_OF_MATERIALS_AND_MATERIAL_ACCESSES = [
    "v1/material/list/search",
    "v1/material/{materialId}",
    "v1/material/access/{materialId}",
    "v1/workspace/media/{workspaceId}/limits",
    "v1/workspace/search"
];

const TAG_TYPES_OF_TOPICS = [
    "v1/topic/list/{projectId}",
    "v1/topic/list/{projectId}/search",
    "v1/topic/list/{projectId}/retrieve-exact",
    "v1/topic/list/project-memberships/{workspaceId}",
    "v1/topic/{topicId}",
    "v1/topic/tag/{topicTag}/workspace/{workspaceId}/project/{projectId}"
];

const TAG_TYPES_OF_PROJECT_WORKFLOW_STATUSES = [
    "v1/project/workflow-status/{projectId}/list"
];

const TAG_TYPES_OF_TASK_CUSTOM_FIELDS = [
    "v1/task/custom-field/workspace/{workspaceId}/workspace-fields-only",
    "v1/task/custom-field/project/{projectId}/workspace-and-project-fields"
];

const TAG_TYPES_OF_TASK_QUICK_FILTERS = [
    "v1/task/quick-filter/project/{projectId}"
];

const tagTypesToInvalidateByWorkspaceActivityDomain: Record<WorkspaceActivityDomain, string[]> = {
    MEMBER: EVERY_TAG_TYPE_BECAUSE_WHAT_THE_ACCOUNT_CAN_SEE_CAN_CHANGE,
    PROJECT: EVERY_TAG_TYPE_BECAUSE_WHAT_THE_ACCOUNT_CAN_SEE_CAN_CHANGE,
    TASK: [...TAG_TYPES_OF_QUERIES_THAT_SHOW_TASKS, ...TAG_TYPES_OF_TASK_DETAILS_AND_NOTIFICATIONS],
    TASK_BOARD: TAG_TYPES_OF_TASK_BOARDS_AND_QUERIES_THAT_SHOW_THEM,
    NOTE: TAG_TYPES_OF_NOTES_AND_NOTE_TAGS,
    NOTEBOOK: [...TAG_TYPES_OF_NOTEBOOKS_AND_NOTEBOOK_MEMBERS, ...TAG_TYPES_OF_NOTES_AND_NOTE_TAGS],
    MATERIAL: TAG_TYPES_OF_MATERIALS_AND_MATERIAL_ACCESSES,
    TOPIC: [...TAG_TYPES_OF_TOPICS, ...TAG_TYPES_OF_QUERIES_THAT_SHOW_TASKS],
    PROJECT_WORKFLOW_STATUS: [...TAG_TYPES_OF_PROJECT_WORKFLOW_STATUSES, ...TAG_TYPES_OF_QUERIES_THAT_SHOW_TASKS],
    TASK_CUSTOM_FIELD: [...TAG_TYPES_OF_TASK_CUSTOM_FIELDS, ...TAG_TYPES_OF_QUERIES_THAT_SHOW_TASKS],
    TASK_QUICK_FILTER: TAG_TYPES_OF_TASK_QUICK_FILTERS
};

const retrieveTagTypesToInvalidateOfDomain = (changedDomain: WorkspaceActivityDomain): string[] =>
    tagTypesToInvalidateByWorkspaceActivityDomain[changedDomain] ?? tagTypes;

export const retrieveTagTypesToInvalidateOfChangedWorkspaceActivityDomains = (changedDomains: WorkspaceActivityDomain[]): string[] => {
    const tagTypesOfEachChangedDomain = changedDomains.flatMap(retrieveTagTypesToInvalidateOfDomain);
    return [...new Set(tagTypesOfEachChangedDomain)];
};
