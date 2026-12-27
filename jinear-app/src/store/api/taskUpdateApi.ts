import type {
    TaskCollaboratorUpdateRequest,
    TaskCustomFieldValueRequest,
    TaskDateUpdateRequest,
    TaskResponse,
    TaskUpdateDescriptionRequest,
    TaskUpdateTitleRequest
} from "@/model/be/jinear-core";
import {api} from "./api";
import {patchTaskDatesInCachedCalendarEvents} from "./patchTaskDatesInCachedCalendarEvents";

export const taskUpdateApi = api.injectEndpoints({
    endpoints: (build) => ({
        updateTaskDescription: build.mutation<TaskResponse, { taskId: string; body: TaskUpdateDescriptionRequest }>({
            query: (req: { taskId: string; body: TaskUpdateDescriptionRequest }) => ({
                url: `v1/task/update/${req.taskId}/description`,
                method: "PUT",
                body: req.body
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/from-workspace/{workspaceName}/{taskTag}"},
                {type: "v1/workspace/activity/filter"},
                {type: "v1/task/list/filter"},
                {type: "v1/workspace/search"},
                {type: "v1/calendar/event/filter"},
                {type: "v1/task-analytics/{workspaceId}/project/{projectId}"}
            ]
        }),
        //
        updateTaskTitle: build.mutation<TaskResponse, { taskId: string; body: TaskUpdateTitleRequest }>({
            query: (req: { taskId: string; body: TaskUpdateTitleRequest }) => ({
                url: `v1/task/update/${req.taskId}/title`,
                method: "PUT",
                body: req.body
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/from-workspace/{workspaceName}/{taskTag}"},
                {type: "v1/workspace/activity/filter"},
                {type: "v1/task/list/filter"},
                {type: "v1/workspace/search"},
                {type: "v1/calendar/event/filter"},
                {type: "v1/task-analytics/{workspaceId}/project/{projectId}"}
            ]
        }),
        //
        updateTaskDates: build.mutation<TaskResponse, { taskId: string; body: TaskDateUpdateRequest }>({
            query: (req: { taskId: string; body: TaskDateUpdateRequest }) => ({
                url: `v1/task/update/${req.taskId}/dates`,
                method: "PUT",
                body: req.body
            }),
            onQueryStarted({taskId, body}, {dispatch, queryFulfilled}) {
                const patch = dispatch(patchTaskDatesInCachedCalendarEvents(taskId, body));
                // Without this a failed move leaves the task sitting on the day it was dropped on.
                queryFulfilled.catch(() => patch.undo());
            },
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/from-workspace/{workspaceName}/{taskTag}"},
                {type: "v1/workspace/activity/filter"},
                {type: "v1/task/reminder/job/{taskReminderId}/next"},
                {type: "v1/task/list/filter"},
                {type: "v1/workspace/search"},
                {type: "v1/calendar/event/filter"},
                {type: "v1/task-analytics/{workspaceId}/project/{projectId}"}
            ]
        }),
        //
        updateTaskCollaborators: build.mutation<TaskResponse, { taskId: string; body: TaskCollaboratorUpdateRequest }>({
            query: (req: { taskId: string; body: TaskCollaboratorUpdateRequest }) => ({
                url: `v1/task/update/${req.taskId}/collaborators`,
                method: "PUT",
                body: req.body
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/from-workspace/{workspaceName}/{taskTag}"},
                {type: "v1/workspace/activity/filter"},
                {type: "v1/task/list/filter"},
                {type: "v1/workspace/search"},
                {type: "v1/calendar/event/filter"},
                {type: "v1/task-analytics/{workspaceId}/project/{projectId}"}
            ]
        }),
        //
        replaceTaskCustomFieldValues: build.mutation<TaskResponse, {
            taskId: string;
            taskCustomFieldId: string;
            body: TaskCustomFieldValueRequest
        }>({
            query: (req: { taskId: string; taskCustomFieldId: string; body: TaskCustomFieldValueRequest }) => ({
                url: `v1/task/update/${req.taskId}/custom-field/${req.taskCustomFieldId}`,
                method: "PUT",
                body: req.body
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/from-workspace/{workspaceName}/{taskTag}"},
                {type: "v1/workspace/activity/filter"},
                {type: "v1/task/list/filter"},
                {type: "v1/workspace/search"},
                {type: "v1/calendar/event/filter"},
                {type: "v1/task-analytics/{workspaceId}/project/{projectId}"},
                {type: "v1/task-board/entry/from-task-board/{taskBoardId}/filter"}
            ]
        }),
        //
        clearTaskCustomFieldValues: build.mutation<TaskResponse, { taskId: string; taskCustomFieldId: string }>({
            query: (req: { taskId: string; taskCustomFieldId: string }) => ({
                url: `v1/task/update/${req.taskId}/custom-field/${req.taskCustomFieldId}`,
                method: "DELETE"
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/from-workspace/{workspaceName}/{taskTag}"},
                {type: "v1/workspace/activity/filter"},
                {type: "v1/task/list/filter"},
                {type: "v1/workspace/search"},
                {type: "v1/calendar/event/filter"},
                {type: "v1/task-analytics/{workspaceId}/project/{projectId}"},
                {type: "v1/task-board/entry/from-task-board/{taskBoardId}/filter"}
            ]
        }),
        //
    })
});

export const {
    useUpdateTaskDescriptionMutation,
    useUpdateTaskTitleMutation,
    useUpdateTaskDatesMutation,
    useUpdateTaskCollaboratorsMutation,
    useReplaceTaskCustomFieldValuesMutation,
    useClearTaskCustomFieldValuesMutation
} = taskUpdateApi;

export const {
    endpoints: {
        updateTaskDescription,
        updateTaskTitle,
        updateTaskDates,
        replaceTaskCustomFieldValues,
        clearTaskCustomFieldValues
    }
} = taskUpdateApi;
