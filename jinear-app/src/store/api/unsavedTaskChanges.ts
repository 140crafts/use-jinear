import type {TaskDto} from "@/model/be/jinear-core";

interface UnsavedTaskChanges {
    taskId: string;
    changes: Partial<TaskDto>;
}

let allUnsavedTaskChanges: UnsavedTaskChanges[] = [];

export const addUnsavedTaskChanges = (unsavedTaskChanges: UnsavedTaskChanges) => {
    allUnsavedTaskChanges = [...allUnsavedTaskChanges, unsavedTaskChanges];
};

export const removeUnsavedTaskChanges = (unsavedTaskChanges: UnsavedTaskChanges) => {
    allUnsavedTaskChanges = allUnsavedTaskChanges.filter((other) => other != unsavedTaskChanges);
};

// A response that arrives while another change of the task is still being saved has the old value of that change.
export const withUnsavedTaskChanges = <T extends TaskDto | null | undefined>(task: T): T =>
    allUnsavedTaskChanges
        .filter(({taskId}) => taskId == task?.taskId)
        .reduce((changedTask, {changes}) => ({...changedTask, ...changes}), task);
