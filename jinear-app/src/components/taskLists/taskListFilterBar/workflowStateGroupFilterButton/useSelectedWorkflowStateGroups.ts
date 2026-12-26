import {queryStateArrayParser, useQueryState} from "@/hooks/useQueryState";
import type {ProjectWorkflowStateGroup} from "@/model/be/jinear-core";

export const WORKFLOW_STATE_GROUPS_IN_WORKFLOW_ORDER: ProjectWorkflowStateGroup[] = ["BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED"];

export const useSelectedWorkflowStateGroupsInWorkflowOrder = () => {
    const selectedWorkflowStateGroups = useQueryState<ProjectWorkflowStateGroup[]>("workflowStateGroups", queryStateArrayParser);
    return WORKFLOW_STATE_GROUPS_IN_WORKFLOW_ORDER.filter(
        (group) => selectedWorkflowStateGroups != null && selectedWorkflowStateGroups.indexOf(group) != -1
    );
};
