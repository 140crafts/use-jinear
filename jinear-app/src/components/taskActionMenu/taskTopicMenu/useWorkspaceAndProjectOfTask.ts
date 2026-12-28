import type {TaskDto} from "@/model/be/jinear-core";
import {useTypedSelector} from "@/store";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectCurrentAccountsWorkspace} from "@/store/slice/accountSlice";

export const useWorkspaceAndProjectOfTask = (task: TaskDto) => {
    const accountsWorkspace = useTypedSelector(selectCurrentAccountsWorkspace(task.workspaceId));
    const {data: projectsResponse} = useRetrieveWorkspaceProjectsQuery(task.workspaceId, {skip: task.project != null});

    return {
        workspace: task.workspace ?? accountsWorkspace,
        project: task.project ?? projectsResponse?.data.find((project) => project.projectId == task.projectId)
    };
};
