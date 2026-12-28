import type {
    BaseResponse, MediaUploadUrlRequest, MediaUploadUrlResponse,
    MediaVisibilityType,
    TaskMediaResponse,
    TaskPaginatedMediaResponse
} from "@/model/be/jinear-core";
import {api} from "./api";

export interface IRetrieveTaskMediaListRequest {
    taskId: string;
}

export interface IRetrieveTaskMediaListFromProject {
    projectId: string;
    page?: number;
}

export interface IUploadTaskMediaRequest {
    taskId: string;
    formData?: FormData;
}

export interface IDeleteTaskMediaRequest {
    taskId: string;
    mediaId: string;
}

export interface IDownloadTaskMediaRequest {
    taskId: string;
    mediaId: string;
}

export interface IMediaUploadUrlRequest {
    taskId: string;
    mediaUploadUrlRequest: MediaUploadUrlRequest;
}

export const taskMediaApi = api.injectEndpoints({
    endpoints: (build) => ({
        retrieveTaskMediaList: build.query<TaskMediaResponse, IRetrieveTaskMediaListRequest>({
            query: ({taskId}: IRetrieveTaskMediaListRequest) => `v1/task/media/${taskId}`,
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task/media/{taskId}",
                    id: `${req.taskId}`
                }
            ]
        }),
        //
        retrieveTaskMediaListFromProject: build.query<TaskPaginatedMediaResponse, IRetrieveTaskMediaListFromProject>({
            query: ({
                        projectId,
                        page = 0
                    }: IRetrieveTaskMediaListFromProject) => `v1/task/media/from-project/${projectId}?page=${page}`,
            providesTags: (_result, _err, {projectId, page = 0}) => [
                {
                    type: "v1/task/media/from-project/{projectId}",
                    id: `${projectId}-${page}`
                }
            ]
        }),
        //
        uploadTaskMedia: build.mutation<BaseResponse, IUploadTaskMediaRequest>({
            query: (req: IUploadTaskMediaRequest) => ({
                url: `v1/task/media/${req.taskId}/upload`,
                method: "POST",
                body: req.formData
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/media/{taskId}", id: req.taskId},
                "v1/task/media/from-project/{projectId}",
                "v1/workspace/activity/filter",
                `v1/workspace/media/{workspaceId}/limits`
            ]
        }),
        //
        deleteTaskMedia: build.mutation<BaseResponse, IDeleteTaskMediaRequest>({
            query: (req: IDeleteTaskMediaRequest) => ({
                url: `v1/task/media/${req.taskId}/delete/${req.mediaId}`,
                method: "DELETE"
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/media/{taskId}", id: req.taskId},
                "v1/task/media/from-project/{projectId}",
                "v1/workspace/activity/filter",
                `v1/workspace/media/{workspaceId}/limits`
            ]
        }),
        //
        downloadTaskMedia: build.query<BaseResponse, IDownloadTaskMediaRequest>({
            query: (req: IDownloadTaskMediaRequest) => ({
                url: `v1/task/media/${req.taskId}/download/${req.mediaId}`,
                method: "GET"
            }),
            providesTags: (_result, _err, req) => [{type: "task-media-download", id: `${req.taskId}-${req.mediaId}`}]
        }),
        //
        updateTaskMediaVisibility: build.mutation<BaseResponse, {
            taskId: string,
            mediaId: string,
            mediaVisibilityType: MediaVisibilityType
        }>({
            query: (req) => ({
                url: `v1/task/media/${req.taskId}/update-visibility/${req.mediaId}/${req.mediaVisibilityType}`,
                method: "POST"
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/media/{taskId}", id: req.taskId},
                "v1/task/media/from-project/{projectId}",
                "v1/workspace/activity/filter"
            ]
        }),
        //
        retrieveTaskMediaUploadUrl: build.mutation<MediaUploadUrlResponse, IMediaUploadUrlRequest>({
            query: (req: IMediaUploadUrlRequest) => ({
                url: `v1/task/media/${req.taskId}/upload-url`,
                method: "POST",
                body: req.mediaUploadUrlRequest
            }),
            invalidatesTags: [`v1/workspace/media/{workspaceId}/limits`]
        }),
        //
        notifyUploadCompleted: build.mutation<MediaUploadUrlResponse, { taskId: string, mediaId: string }>({
            query: (req: { taskId: string, mediaId: string }) => ({
                url: `v1/task/media/${req.taskId}/upload-url/notify/${req.mediaId}`,
                method: "POST"
            }),
            invalidatesTags: (_result, _err, req) => [
                {type: "v1/task/media/{taskId}", id: req.taskId},
                "v1/task/media/from-project/{projectId}",
                "v1/workspace/activity/filter",
                `v1/workspace/media/{workspaceId}/limits`
            ]
        })
        //
    })
});

export const {
    useRetrieveTaskMediaListQuery,
    useRetrieveTaskMediaListFromProjectQuery,
    useUploadTaskMediaMutation,
    useDeleteTaskMediaMutation,
    useDownloadTaskMediaQuery,
    useUpdateTaskMediaVisibilityMutation,
    useRetrieveTaskMediaUploadUrlMutation,
    useNotifyUploadCompletedMutation
} = taskMediaApi;

export const {
    endpoints: {
        retrieveTaskMediaList,
        uploadTaskMedia,
        deleteTaskMedia,
        downloadTaskMedia,
        updateTaskMediaVisibility,
        retrieveTaskMediaUploadUrl,
        notifyUploadCompleted
    }
} = taskMediaApi;
