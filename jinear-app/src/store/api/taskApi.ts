import type {TaskInitializeRequest, TaskResponse} from "@/model/be/jinear-core";
import {api} from "./api";
import {withUnsavedTaskChanges} from "./unsavedTaskChanges";

export const taskApi = api.injectEndpoints({
    endpoints: (build) => ({
        initializeTask: build.mutation<TaskResponse, TaskInitializeRequest>({
            query: (body: TaskInitializeRequest) => ({
                url: `v1/task`,
                method: "POST",
                body,
            }),
            invalidatesTags: [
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
                "v1/notification/event/{workspaceId}/unread-count",
            ],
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

export const {useInitializeTaskMutation, useRetrieveWithWorkspaceNameAndProjectTagNoQuery} = taskApi;

export const {
    endpoints: {initializeTask, retrieveWithWorkspaceNameAndProjectTagNo},
} = taskApi;
