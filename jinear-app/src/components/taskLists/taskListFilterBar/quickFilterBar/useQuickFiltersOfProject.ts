import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";
import type {TaskQuickFilterDto} from "@/model/be/jinear-core";
import {useRetrieveQuickFiltersOfProjectInOrderQuery} from "@/store/api/taskQuickFilterApi";
import {useProject} from "../context/TaskListFilterBarContext";

const NO_QUICK_FILTERS: TaskQuickFilterDto[] = [];

export const useQuickFiltersOfProject = () => {
    const project = useProject();
    const projectId = project?.projectId;
    const {currentData: quickFiltersResponse} = useRetrieveQuickFiltersOfProjectInOrderQuery(
        {projectId: projectId ?? ""},
        {skip: projectId == null}
    );
    const isAdmin = useWorkspaceOwnerOrAdminOrProjectAdmin({workspaceId: project?.workspaceId, projectId});

    return {
        projectId,
        quickFilters: quickFiltersResponse?.data ?? NO_QUICK_FILTERS,
        canEditQuickFilters: isAdmin && quickFiltersResponse != null
    };
};
