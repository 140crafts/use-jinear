import type {TaskDto} from "@/model/be/jinear-core";
import {createContext, useContext} from "react";

export interface TaskSelection {
    selectedTasks: TaskDto[];
    toggleSelected: (task: TaskDto) => void;
    selectRangeTo: (task: TaskDto) => void;
    clearSelection: () => void;
}

const TaskSelectionContext = createContext<TaskSelection | null>(null);

export default TaskSelectionContext;

export const useTaskSelection = () => useContext(TaskSelectionContext);
