import type {TaskDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {patchTaskInCachedResponses} from "@/store/api/patchTaskInCachedResponses";
import {addUnsavedTaskChanges, removeUnsavedTaskChanges, withUnsavedTaskChanges} from "@/store/api/unsavedTaskChanges";

type UpdateResult = {error?: unknown};

const valuesOfChangedFields = (task: TaskDto, changes: Partial<TaskDto>): Partial<TaskDto> => {
    const changedFields = Object.keys(changes) as (keyof TaskDto)[];
    return Object.fromEntries(changedFields.map((field) => [field, task[field]]));
};

export const useUpdateTasksOptimistically = () => {
    const dispatch = useAppDispatch();

    return async (
        tasks: TaskDto[],
        changesOfTask: (task: TaskDto) => Partial<TaskDto>,
        sendUpdateRequest: () => Promise<UpdateResult>
    ) => {
        if (tasks.length == 0) {
            return true;
        }
        const updates = tasks.map((task) => ({task, unsavedTaskChanges: {taskId: task.taskId, changes: changesOfTask(task)}}));
        updates.forEach(({unsavedTaskChanges}) => {
            addUnsavedTaskChanges(unsavedTaskChanges);
            dispatch(patchTaskInCachedResponses(unsavedTaskChanges.taskId, unsavedTaskChanges.changes));
        });

        const {error} = await sendUpdateRequest();
        updates.forEach(({unsavedTaskChanges}) => removeUnsavedTaskChanges(unsavedTaskChanges));
        if (error) {
            updates.forEach(({task, unsavedTaskChanges}) => {
                const previousValues = valuesOfChangedFields(withUnsavedTaskChanges(task), unsavedTaskChanges.changes);
                dispatch(patchTaskInCachedResponses(task.taskId, previousValues));
            });
        }
        return !error;
    };
};

export const useUpdateTaskOptimistically = (task: TaskDto) => {
    const updateTasksOptimistically = useUpdateTasksOptimistically();

    return (changes: Partial<TaskDto>, sendUpdateRequest: () => Promise<UpdateResult>) =>
        updateTasksOptimistically([task], () => changes, sendUpdateRequest);
};
