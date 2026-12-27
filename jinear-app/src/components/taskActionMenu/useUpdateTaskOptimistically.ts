import type {TaskDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {patchTaskInCachedResponses} from "@/store/api/patchTaskInCachedResponses";
import {addUnsavedTaskChanges, removeUnsavedTaskChanges, withUnsavedTaskChanges} from "@/store/api/unsavedTaskChanges";

const valuesOfChangedFields = (task: TaskDto, changes: Partial<TaskDto>): Partial<TaskDto> => {
    const changedFields = Object.keys(changes) as (keyof TaskDto)[];
    return Object.fromEntries(changedFields.map((field) => [field, task[field]]));
};

export const useUpdateTaskOptimistically = (task: TaskDto) => {
    const dispatch = useAppDispatch();

    return async (changes: Partial<TaskDto>, sendUpdateRequest: () => Promise<{error?: unknown}>) => {
        const unsavedTaskChanges = {taskId: task.taskId, changes};
        addUnsavedTaskChanges(unsavedTaskChanges);
        dispatch(patchTaskInCachedResponses(task.taskId, changes));
        const {error} = await sendUpdateRequest();
        removeUnsavedTaskChanges(unsavedTaskChanges);
        if (error) {
            const previousValues = valuesOfChangedFields(withUnsavedTaskChanges(task), changes);
            dispatch(patchTaskInCachedResponses(task.taskId, previousValues));
        }
        return error == null;
    };
};
