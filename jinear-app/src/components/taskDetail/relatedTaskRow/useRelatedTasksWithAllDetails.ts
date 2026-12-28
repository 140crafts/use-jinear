import type {RelatedTaskDto, TaskDto} from "@/model/be/jinear-core";
import {useFilterTasksQuery} from "@/store/api/taskListingApi";

const MAX_TASK_TAGS = 250;

const taskTagOf = (relatedTask: RelatedTaskDto) => `${relatedTask.project?.tag}-${relatedTask.projectTagNo}`.toLowerCase();

export const useRelatedTasksWithAllDetails = (
    workspaceId: string,
    relatedTasks: (RelatedTaskDto | null | undefined)[]
): Map<string, TaskDto> => {
    const taskTags = relatedTasks
        .filter((relatedTask): relatedTask is RelatedTaskDto => relatedTask?.project != null)
        .map(taskTagOf)
        .sort()
        .slice(0, MAX_TASK_TAGS);

    const {currentData, data} = useFilterTasksQuery(
        {workspaceId, taskTags, page: 0, size: MAX_TASK_TAGS},
        {skip: taskTags.length == 0}
    );
    const tasks = (currentData ?? data)?.data.content ?? [];

    return new Map(tasks.map((task) => [task.taskId, task]));
};
