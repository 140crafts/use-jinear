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
        sendUpdateRequestOfTask: (task: TaskDto, anotherTaskUpdateFollows: boolean) => Promise<UpdateResult>
    ) => {
        const updates = tasks.map((task) => ({task, unsavedTaskChanges: {taskId: task.taskId, changes: changesOfTask(task)}}));
        updates.forEach(({unsavedTaskChanges}) => {
            addUnsavedTaskChanges(unsavedTaskChanges);
            dispatch(patchTaskInCachedResponses(unsavedTaskChanges.taskId, unsavedTaskChanges.changes));
        });

        let allUpdatesAreSaved = true;
        // One request at a time: the server locks a topic during an update and rejects a second one for the same topic.
        for (const [index, {task, unsavedTaskChanges}] of updates.entries()) {
            const anotherTaskUpdateFollows = index != updates.length - 1;
            const {error} = await sendUpdateRequestOfTask(task, anotherTaskUpdateFollows);
            removeUnsavedTaskChanges(unsavedTaskChanges);
            if (error) {
                allUpdatesAreSaved = false;
                const previousValues = valuesOfChangedFields(withUnsavedTaskChanges(task), unsavedTaskChanges.changes);
                dispatch(patchTaskInCachedResponses(task.taskId, previousValues));
            }
        }
        return allUpdatesAreSaved;
    };
};

export const useUpdateTaskOptimistically = (task: TaskDto) => {
    const updateTasksOptimistically = useUpdateTasksOptimistically();

    return (changes: Partial<TaskDto>, sendUpdateRequest: () => Promise<UpdateResult>) =>
        updateTasksOptimistically([task], () => changes, sendUpdateRequest);
};
