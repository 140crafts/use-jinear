import type {
    BaseResponse,
    ProjectInitializeRequest,
    ProjectListingResponse,
    ProjectNameUpdateRequest,
    ProjectResponse,
    ProjectStateType,
    ProjectTaskVisibilityType,
} from "@/model/be/jinear-core";
import {api, tagTypes} from "./api";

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
} = projectApi;

export const {
    endpoints: {initializeProject, retrieveWorkspaceProjects, updateProjectTaskVisibilityType, updateProjectName, updateProjectState},
} = projectApi;
