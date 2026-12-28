import type {TaskDto} from "@/model/be/jinear-core";
import type {AppDispatch, RootState} from "@/store";
import {api} from "./api";
import {calendarEventApi} from "./calendarEventApi";
import {taskApi} from "./taskApi";
import {taskBoardEntryApi} from "./taskBoardEntryApi";
import {taskListingApi} from "./taskListingApi";

const TAGS_OF_RESPONSES_WITH_TASKS = [
    "v1/task/from-workspace/{workspaceName}/{taskTag}",
    "v1/task/list/filter",
    "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
    "v1/calendar/event/filter"
] as const;

export const patchTaskInCachedResponses = (taskId: string, changes: Partial<TaskDto>) =>
    (dispatch: AppDispatch, getState: () => RootState) => {
        const patchTask = (task?: TaskDto | null) => {
            if (task?.taskId == taskId) {
                Object.assign(task, changes);
            }
        };

        api.util.selectInvalidatedBy(getState(), [...TAGS_OF_RESPONSES_WITH_TASKS])
            .forEach(({endpointName, originalArgs}) => {
                switch (endpointName) {
                    case "retrieveWithWorkspaceNameAndProjectTagNo":
                        dispatch(taskApi.util.updateQueryData(endpointName, originalArgs, (draft) => patchTask(draft.data)));
                        break;
                    case "filterTasks":
                        dispatch(taskListingApi.util.updateQueryData(endpointName, originalArgs, (draft) => draft.data.content.forEach(patchTask)));
                        break;
                    case "filterFromTaskBoard":
                        dispatch(taskBoardEntryApi.util.updateQueryData(endpointName, originalArgs, (draft) => draft.data.content.forEach((entry) => patchTask(entry.task))));
                        break;
                    case "filterCalendarEvents":
                        dispatch(calendarEventApi.util.updateQueryData(endpointName, originalArgs, (draft) => draft.data.forEach((event) => patchTask(event.relatedTask))));
                        break;
                }
            });
    };
