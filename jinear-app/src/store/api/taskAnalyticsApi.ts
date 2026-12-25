import type {TaskNumbersResponse} from "@/model/be/jinear-core";
import {api} from "./api";

export const taskAnalyticsApi = api.injectEndpoints({
    endpoints: (build) => ({
        //
        retrieveTaskNumbers: build.query<TaskNumbersResponse, { workspaceId: string; projectId: string }>({
            query: (req: {
                workspaceId: string;
                projectId: string
            }) => `v1/task-analytics/${req.workspaceId}/project/${req.projectId}`,
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task-analytics/{workspaceId}/project/{projectId}",
                    id: req.workspaceId + req.projectId,
                },
            ],
        }),
        //
    }),
});

export const {useRetrieveTaskNumbersQuery} = taskAnalyticsApi;

export const {
    endpoints: {retrieveTaskNumbers},
} = taskAnalyticsApi;
