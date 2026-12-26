import type {
    BaseResponse,
    ProjectIconAndIconColorChangeRequest,
    ProjectInitializeRequest,
    ProjectListingResponse,
    ProjectNameUpdateRequest,
    ProjectResponse,
    ProjectStateType,
    ProjectTaskVisibilityType,
} from "@/model/be/jinear-core";
import {api, tagTypes} from "./api";

const TAG_TYPES_OF_QUERIES_THAT_SHOW_PROJECT_ICONS_AND_COVER_IMAGES = [
    "v1/project/from-workspace/{workspaceId}",
    "v1/project/member/memberships/{workspaceId}",
];

export const projectApi = api.injectEndpoints({
    endpoints: (build) => ({
        initializeProject: build.mutation<ProjectResponse, ProjectInitializeRequest>({
            query: (body: ProjectInitializeRequest) => ({
                url: `v1/project`,
                method: "POST",
                body,
            }),
            invalidatesTags: [
                "v1/project/from-workspace/{workspaceId}",
                "v1/workspace/activity/filter",
                "v1/project/member/list/{projectId}",
                "v1/project/member/memberships/{workspaceId}",
                "v1/topic/list/project-memberships/{workspaceId}",
            ],
        }),
        //
        retrieveWorkspaceProjects: build.query<ProjectListingResponse, string>({
            query: (workspaceId: string) => `v1/project/from-workspace/${workspaceId}`,
            providesTags: (_result, _err, workspaceId) => [
                {
                    type: "v1/project/from-workspace/{workspaceId}",
                    id: workspaceId,
                },
            ],
        }),
        //
        updateProjectTaskVisibilityType: build.mutation<ProjectResponse, {
            projectId: string;
            taskVisibilityType: ProjectTaskVisibilityType
        }>({
            query: ({projectId, taskVisibilityType}) => ({
                url: `v1/project/${projectId}/task-visibility-type/${taskVisibilityType}`,
                method: "PUT",
            }),
            invalidatesTags: tagTypes,
        }),
        //
        updateProjectName: build.mutation<BaseResponse, { projectId: string; body: ProjectNameUpdateRequest }>({
            query: ({projectId, body}) => ({
                url: `v1/project/${projectId}/name`,
                method: "PUT",
                body,
            }),
            invalidatesTags: tagTypes,
        }),
        //
        changeProjectIconAndIconColor: build.mutation<BaseResponse, { projectId: string; body: ProjectIconAndIconColorChangeRequest }>({
            query: ({projectId, body}) => ({
                url: `v1/project/${projectId}/icon`,
                method: "PUT",
                body,
            }),
            invalidatesTags: TAG_TYPES_OF_QUERIES_THAT_SHOW_PROJECT_ICONS_AND_COVER_IMAGES,
        }),
        //
        changeProjectProfilePicture: build.mutation<BaseResponse, { projectId: string; formData: FormData }>({
            query: ({projectId, formData}) => ({
                url: `v1/project/media/${projectId}/profile-picture`,
                method: "POST",
                body: formData,
            }),
            invalidatesTags: TAG_TYPES_OF_QUERIES_THAT_SHOW_PROJECT_ICONS_AND_COVER_IMAGES,
        }),
        //
        removeProjectProfilePicture: build.mutation<BaseResponse, { projectId: string }>({
            query: ({projectId}) => ({
                url: `v1/project/media/${projectId}/profile-picture`,
                method: "DELETE",
            }),
            invalidatesTags: TAG_TYPES_OF_QUERIES_THAT_SHOW_PROJECT_ICONS_AND_COVER_IMAGES,
        }),
        //
        changeProjectCoverImage: build.mutation<BaseResponse, { projectId: string; formData: FormData }>({
            query: ({projectId, formData}) => ({
                url: `v1/project/media/${projectId}/cover-image`,
                method: "POST",
                body: formData,
            }),
            invalidatesTags: TAG_TYPES_OF_QUERIES_THAT_SHOW_PROJECT_ICONS_AND_COVER_IMAGES,
        }),
        //
        removeProjectCoverImage: build.mutation<BaseResponse, { projectId: string }>({
            query: ({projectId}) => ({
                url: `v1/project/media/${projectId}/cover-image`,
                method: "DELETE",
            }),
            invalidatesTags: TAG_TYPES_OF_QUERIES_THAT_SHOW_PROJECT_ICONS_AND_COVER_IMAGES,
        }),
        //
        updateProjectState: build.mutation<ProjectResponse, { projectId: string; projectState: ProjectStateType }>({
            query: ({projectId, projectState}) => ({
                url: `v1/project/${projectId}/project-state/${projectState}`,
                method: "PUT",
            }),
            invalidatesTags: tagTypes,
        }),
        //
    }),
});

export const {
    useInitializeProjectMutation,
    useRetrieveWorkspaceProjectsQuery,
    useUpdateProjectTaskVisibilityTypeMutation,
    useUpdateProjectNameMutation,
    useUpdateProjectStateMutation,
    useChangeProjectIconAndIconColorMutation,
    useChangeProjectProfilePictureMutation,
    useRemoveProjectProfilePictureMutation,
    useChangeProjectCoverImageMutation,
    useRemoveProjectCoverImageMutation,
} = projectApi;

export const {
    endpoints: {
        initializeProject,
        retrieveWorkspaceProjects,
        updateProjectTaskVisibilityType,
        updateProjectName,
        updateProjectState,
        changeProjectIconAndIconColor,
        changeProjectProfilePicture,
        removeProjectProfilePicture,
        changeProjectCoverImage,
        removeProjectCoverImage,
    },
} = projectApi;
