import type {TeamDto, WorkspaceDto} from "@/model/be/jinear-core";
import {createContext, useContext} from "react";

interface ITaskListFilterBarContext {
    workspace?: WorkspaceDto;
    team?: TeamDto;
    listsTasksOfMultipleTeams?: boolean;
}

const TaskListFilterBarContext = createContext<ITaskListFilterBarContext>({
    workspace: undefined,
    team: undefined,
    listsTasksOfMultipleTeams: false,
});

export default TaskListFilterBarContext;

export function useWorkspace() {
    const ctx = useContext(TaskListFilterBarContext);
    return ctx.workspace;
}

export function useTeam() {
    const ctx = useContext(TaskListFilterBarContext);
    return ctx.team;
}

export function useListsTasksOfMultipleTeams() {
    const ctx = useContext(TaskListFilterBarContext);
    return ctx.listsTasksOfMultipleTeams == true;
}
