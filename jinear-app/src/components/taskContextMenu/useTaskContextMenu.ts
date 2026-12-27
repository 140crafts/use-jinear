import type React from "react";
import {useTaskSelection} from "@/components/taskLists/taskSelection/TaskSelectionContext";
import type {TaskDto} from "@/model/be/jinear-core";
import {popTaskContextMenu} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";

const useOpenContextMenuForTaskOrSelectedTasks = () => {
    const dispatch = useAppDispatch();
    const taskSelection = useTaskSelection();

    return (task: TaskDto, x: number, y: number) => {
        const taskIsSelected = taskSelection?.selectedTasks.some((selectedTask) => selectedTask.taskId == task.taskId);
        if (!taskIsSelected) {
            taskSelection?.clearSelection();
        }
        const tasks = taskSelection && taskIsSelected ? taskSelection.selectedTasks : [task];
        dispatch(popTaskContextMenu({visible: true, tasks, x, y}));
    };
};

export const useTaskContextMenu = (task?: TaskDto | null) => {
    const openContextMenuForTaskOrSelectedTasks = useOpenContextMenuForTaskOrSelectedTasks();

    return (event: React.MouseEvent<HTMLElement>) => {
        if (!task) {
            return;
        }
        event.preventDefault();
        event.stopPropagation();
        const openedFromKeyboard = event.clientX == 0 && event.clientY == 0;
        const rect = event.currentTarget.getBoundingClientRect();
        const x = openedFromKeyboard ? rect.left : event.clientX;
        const y = openedFromKeyboard ? rect.bottom : event.clientY;
        openContextMenuForTaskOrSelectedTasks(task, x, y);
    };
};

export const useTaskContextMenuBelowClickedElement = (task?: TaskDto | null) => {
    const openContextMenuForTaskOrSelectedTasks = useOpenContextMenuForTaskOrSelectedTasks();

    return (event: React.MouseEvent<HTMLElement>) => {
        if (!task) {
            return;
        }
        event.preventDefault();
        event.stopPropagation();
        const rect = event.currentTarget.getBoundingClientRect();
        openContextMenuForTaskOrSelectedTasks(task, rect.left, rect.bottom);
    };
};
