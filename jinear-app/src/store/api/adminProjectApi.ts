import type {
    AdminProjectMemberAddRequest,
    AdminProjectRenameRequest,
    BaseResponse,
    ProjectInitializeRequest,
    ProjectListingResponse,
    ProjectMemberListingResponse,
    ProjectResponse
} from "@/model/be/jinear-core";
import {api} from "./api";

export const adminProjectApi = api.injectEndpoints({
    endpoints: (build) => ({
        adminRetrieveWorkspaceProjects: build.query<ProjectListingResponse, { workspaceId: string }>({
            query: ({workspaceId}) => `v1/admin/project/list/${workspaceId}`,
            providesTags: (_result, _err, {workspaceId}) => [
                {
                    type: "v1/admin/project/list/{workspaceId}",
                    id: workspaceId,
                },
            ],
        }),
        //
        adminInitializeProject: build.mutation<ProjectResponse, ProjectInitializeRequest>({
            query: (body: ProjectInitializeRequest) => ({
                url: `v1/admin/project`,
                method: "POST",
                body
            }),
            invalidatesTags: ["v1/admin/project/list/{workspaceId}"]
        }),
        //
        adminRenameProject: build.mutation<BaseResponse, { projectId: string; body: AdminProjectRenameRequest }>({
            query: ({projectId, body}) => ({
                url: `v1/admin/project/${projectId}/name`,
                method: "PUT",
                body
            }),
            invalidatesTags: ["v1/admin/project/list/{workspaceId}", "v1/admin/account/{accountId}/projects"]
        }),
        //
        adminDeleteProject: build.mutation<BaseResponse, { projectId: string }>({
            query: ({projectId}) => ({
                url: `v1/admin/project/${projectId}`,
                method: "DELETE",
            }),
            invalidatesTags: ["v1/admin/project/list/{workspaceId}", "v1/admin/account/{accountId}/projects"]
        }),
        //
        adminRetrieveProjectMembers: build.query<ProjectMemberListingResponse, { projectId: string; page?: number }>({
            query: ({projectId, page = 0}) => `v1/admin/project/${projectId}/member/list?page=${page}`,
            providesTags: (_result, _err, {projectId, page = 0}) => [
                {
                    type: "v1/admin/project/{projectId}/member/list",
                    id: `${projectId}-${page}`,
                },
            ],
        }),
        //
        adminAddProjectMember: build.mutation<BaseResponse, { projectId: string; body: AdminProjectMemberAddRequest }>({
            query: ({projectId, body}) => ({
                url: `v1/admin/project/${projectId}/member`,
                method: "POST",
                body
            }),
            invalidatesTags: ["v1/admin/project/{projectId}/member/list", "v1/admin/account/{accountId}/projects"]
        }),
        //
        adminRemoveProjectMember: build.mutation<BaseResponse, { projectMemberId: string }>({
            query: ({projectMemberId}) => ({
                url: `v1/admin/project/member/${projectMemberId}`,
                method: "DELETE",
            }),
            invalidatesTags: ["v1/admin/project/{projectId}/member/list", "v1/admin/account/{accountId}/projects"]
        }),
        //
    }),
});

export const {
    useAdminRetrieveWorkspaceProjectsQuery,
    useAdminInitializeProjectMutation,
    useAdminRenameProjectMutation,
    useAdminDeleteProjectMutation,
    useAdminRetrieveProjectMembersQuery,
    useAdminAddProjectMemberMutation,
    useAdminRemoveProjectMemberMutation
} = adminProjectApi;

export const {
    endpoints: {
        adminRetrieveWorkspaceProjects,
        adminInitializeProject,
        adminRenameProject,
        adminDeleteProject,
        adminRetrieveProjectMembers,
        adminAddProjectMember,
        adminRemoveProjectMember
    },
} = adminProjectApi;
