import type {TeamWorkflowStateGroup} from "@/model/be/jinear-core";

const UNDONE_WORKFLOW_STATE_GROUPS: TeamWorkflowStateGroup[] = ["BACKLOG", "NOT_STARTED", "STARTED"];

export const allTasksPath = (workspaceUsername: string) => `/${workspaceUsername}/tasks/all-tasks`;

export const allTasksPathWithUndoneFilter = (workspaceUsername: string) =>
    `${allTasksPath(workspaceUsername)}?workflowStateGroups=${UNDONE_WORKFLOW_STATE_GROUPS.join(",")}`;

export const isOnlyAssigneeTheAccount = (assigneeIds?: string[] | null, accountId?: string | null) =>
    accountId != null && assigneeIds?.length == 1 && assigneeIds[0] == accountId;

export const assignmentsPath = (workspaceUsername: string, accountId: string) =>
    `${allTasksPath(workspaceUsername)}?assigneeIds=${accountId}`;
