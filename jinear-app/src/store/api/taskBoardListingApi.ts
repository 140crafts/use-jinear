import type {TaskAndTaskBoardRelationResponse, TaskBoardListingPaginatedResponse} from "@/model/be/jinear-core";
import {api} from "./api";

interface ITaskBoardListingRequest {
    workspaceId: string;
    projectId: string;
    page?: number;
}

interface ITaskBoardFilterRequest extends ITaskBoardListingRequest {
    name: string;
}

interface IWorkspaceTaskBoardListingRequest {
    workspaceId: string;
    page?: number;
    name: string;
}

interface IRetrieveTaskAndTaskBoardsRelation {
    taskId: string;
    filterRecentsByName: string;
}

export const taskBoardListingApi = api.injectEndpoints({
    endpoints: (build) => ({
        retrieveAllTaskBoards: build.query<TaskBoardListingPaginatedResponse, ITaskBoardListingRequest>({
            query: ({workspaceId, projectId, page = 0}: ITaskBoardListingRequest) =>
                `v1/task-board/list/${workspaceId}/project/${projectId}?page=${page}`,
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task-board/list/{workspaceId}/project/{projectId}",
                    id: `${req.workspaceId}-${req.projectId}-${req.page}`,
                },
            ],
        }),
        //
        filterTaskBoards: build.query<TaskBoardListingPaginatedResponse, ITaskBoardFilterRequest>({
            query: ({workspaceId, projectId, name = "", page = 0}: ITaskBoardFilterRequest) =>
                `v1/task-board/list/${workspaceId}/project/${projectId}/filter?name=${encodeURI(name)}&page=${page}`,
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task-board/list/{workspaceId}/project/{projectId}/filter",
                    id: `${req.workspaceId}-${req.projectId}-${req.page}-${req.name}`,
                },
            ],
        }),
        //
        filterWorkspaceTaskBoards: build.query<TaskBoardListingPaginatedResponse, IWorkspaceTaskBoardListingRequest>({
            query: ({workspaceId, name = "", page = 0}: IWorkspaceTaskBoardListingRequest) =>
                `v1/task-board/list/${workspaceId}/filter?name=${encodeURI(name)}&page=${page}`,
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task-board/list/{workspaceId}/filter",
                    id: `${req.workspaceId}-${req.page}-${req.name}`,
                },
            ],
        }),
        //
        retrieveTaskAndTaskBoardsRelation: build.query<TaskAndTaskBoardRelationResponse, IRetrieveTaskAndTaskBoardsRelation>({
            query: ({taskId, filterRecentsByName = ""}: IRetrieveTaskAndTaskBoardsRelation) =>
                `v1/task-board/list/related-with-task/${taskId}?filterRecentsByName=${encodeURI(filterRecentsByName)}`,
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task-board/list/related-with-task/{taskId}",
                    id: `${req.taskId}-${req.filterRecentsByName}`,
                },
            ],
        }),
        //
    }),
});

export const {
    useRetrieveAllTaskBoardsQuery,
    useFilterTaskBoardsQuery,
    useRetrieveTaskAndTaskBoardsRelationQuery,
    useFilterWorkspaceTaskBoardsQuery
} =
    taskBoardListingApi;

export const {
    endpoints: {retrieveAllTaskBoards, filterTaskBoards, retrieveTaskAndTaskBoardsRelation, filterWorkspaceTaskBoards},
} = taskBoardListingApi;
