import type {TaskInitializeRequest, TaskResponse} from "@/model/be/jinear-core";
import {api} from "./api";
import {withUnsavedTaskChanges} from "./unsavedTaskChanges";

const TAGS_OF_RESPONSES_THAT_CHANGE_WITH_A_NEW_TASK = [
    "v1/task/from-workspace/{workspaceName}/{taskTag}",
    "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
    "v1/task/list/filter",
    "v1/calendar/event/filter",
    "v1/workspace/activity/filter",
    "v1/task-analytics/{workspaceId}/project/{projectId}",
    "v1/task/search/${workspaceId}",
    "v1/workspace/search",
    "v1/notification/event/{workspaceId}",
    "v1/notification/event/{workspaceId}/project/{projectId}",
    "v1/notification/event/{workspaceId}/unread-count"
] as const;

export const taskApi = api.injectEndpoints({
    endpoints: (build) => ({
        initializeTask: build.mutation<TaskResponse, TaskInitializeRequest>({
            query: (body: TaskInitializeRequest) => ({
                url: `v1/task`,
                method: "POST",
                body,
            }),
            invalidatesTags: [...TAGS_OF_RESPONSES_THAT_CHANGE_WITH_A_NEW_TASK],
        }),
        //
        duplicateTask: build.mutation<TaskResponse, { taskId: string }>({
            query: ({taskId}) => ({
                url: `v1/task/${taskId}/duplicate`,
                method: "POST",
            }),
            invalidatesTags: [...TAGS_OF_RESPONSES_THAT_CHANGE_WITH_A_NEW_TASK],
        }),
        //
        retrieveWithWorkspaceNameAndProjectTagNo: build.query<
            TaskResponse,
            {
                workspaceName: string;
                taskTag: string;
            }
        >({
            query: (req: {
                workspaceName: string;
                taskTag: string
            }) => `v1/task/from-workspace/${req.workspaceName}/${req.taskTag}`,
            transformResponse: (response: TaskResponse) => ({...response, data: withUnsavedTaskChanges(response.data)}),
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task/from-workspace/{workspaceName}/{taskTag}",
                    id: `${req.workspaceName}/${req.taskTag}`,
                },
            ],
        }),
    }),
});

export const {useInitializeTaskMutation, useDuplicateTaskMutation, useRetrieveWithWorkspaceNameAndProjectTagNoQuery} = taskApi;

export const {
    endpoints: {initializeTask, duplicateTask, retrieveWithWorkspaceNameAndProjectTagNo},
} = taskApi;
