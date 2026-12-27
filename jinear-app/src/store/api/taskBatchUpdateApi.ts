import type {
    BaseResponse,
    TaskBatchAssigneeUpdateRequest,
    TaskBatchDatesUpdateRequest,
    TaskBatchTopicUpdateRequest,
    TaskBatchWorkflowStatusUpdateRequest
} from "@/model/be/jinear-core";
import {api} from "./api";
import {patchTaskDatesInCachedCalendarEvents} from "./patchTaskDatesInCachedCalendarEvents";

const TAGS_OF_RESPONSES_WITH_TASK_DETAILS = [
    "v1/task/from-workspace/{workspaceName}/{taskTag}",
    "v1/task/list/filter",
    "v1/workspace/search",
    "v1/calendar/event/filter",
    "v1/workspace/activity/filter",
    "v1/task-analytics/{workspaceId}/project/{projectId}"
] as const;

export const taskBatchUpdateApi = api.injectEndpoints({
    endpoints: (build) => ({
        updateWorkflowStatusOfTasks: build.mutation<BaseResponse, TaskBatchWorkflowStatusUpdateRequest>({
            query: (body) => ({
                url: "v1/task/batch-update/workflow-status",
                method: "PUT",
                body
            }),
            invalidatesTags: [...TAGS_OF_RESPONSES_WITH_TASK_DETAILS, "v1/task-board/entry/from-task-board/{taskBoardId}/filter"]
        }),
        //
        updateTopicOfTasks: build.mutation<BaseResponse, TaskBatchTopicUpdateRequest>({
            query: (body) => ({
                url: "v1/task/batch-update/topic",
                method: "PUT",
                body
            }),
            invalidatesTags: [...TAGS_OF_RESPONSES_WITH_TASK_DETAILS]
        }),
        //
        updateAssigneeOfTasks: build.mutation<BaseResponse, TaskBatchAssigneeUpdateRequest>({
            query: (body) => ({
                url: "v1/task/batch-update/assignee",
                method: "PUT",
                body
            }),
            invalidatesTags: [...TAGS_OF_RESPONSES_WITH_TASK_DETAILS]
        }),
        //
        updateDatesOfTasks: build.mutation<BaseResponse, TaskBatchDatesUpdateRequest>({
            query: (body) => ({
                url: "v1/task/batch-update/dates",
                method: "PUT",
                body
            }),
            onQueryStarted({datesOfTasks}, {dispatch, queryFulfilled}) {
                const patches = datesOfTasks.map(({taskId, ...newDates}) => dispatch(patchTaskDatesInCachedCalendarEvents(taskId, newDates)));
                queryFulfilled.catch(() => patches.forEach((patch) => patch.undo()));
            },
            invalidatesTags: [...TAGS_OF_RESPONSES_WITH_TASK_DETAILS, "v1/task/reminder/job/{taskReminderId}/next"]
        }),
        //
    })
});

export const {
    useUpdateWorkflowStatusOfTasksMutation,
    useUpdateTopicOfTasksMutation,
    useUpdateAssigneeOfTasksMutation,
    useUpdateDatesOfTasksMutation
} = taskBatchUpdateApi;
