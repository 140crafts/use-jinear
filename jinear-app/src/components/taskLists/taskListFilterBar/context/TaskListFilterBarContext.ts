import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import {createContext, useContext} from "react";

interface ITaskListFilterBarContext {
    workspace?: WorkspaceDto;
    project?: ProjectDto;
    listsTasksOfMultipleProjects?: boolean;
}

const TaskListFilterBarContext = createContext<ITaskListFilterBarContext>({
    workspace: undefined,
    project: undefined,
    listsTasksOfMultipleProjects: false,
});

export default TaskListFilterBarContext;

export function useWorkspace() {
    const ctx = useContext(TaskListFilterBarContext);
    return ctx.workspace;
}

export function useProject() {
    const ctx = useContext(TaskListFilterBarContext);
    return ctx.project;
}

export function useListsTasksOfMultipleProjects() {
    const ctx = useContext(TaskListFilterBarContext);
    return ctx.listsTasksOfMultipleProjects == true;
}
