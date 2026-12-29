import {useProject, useWorkspace} from "../context/TaskListFilterBarContext";
import {useCustomFieldFilters} from "./useCustomFieldFilters";

export const useCustomFieldFiltersOfFilterBar = () => {
    const workspace = useWorkspace();
    const project = useProject();
    return useCustomFieldFilters({
        workspaceId: workspace?.workspaceId,
        projectIdOrUndefinedForWorkspaceFieldsOnly: project?.projectId
    });
};
