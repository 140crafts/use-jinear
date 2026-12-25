import type {
    AddProjectMemberRequest,
    BaseResponse,
    ProjectMemberListingResponse,
    ProjectMembershipsResponse
} from "@/model/be/jinear-core";
import {api} from "./api";

export const projectMemberApi = api.injectEndpoints({
    endpoints: (build) => ({
        retrieveProjectMembers: build.query<ProjectMemberListingResponse, { projectId: string; page?: number }>({
            query: ({projectId, page = 0}) => `v1/project/member/list/${projectId}?page=${page}`,
            providesTags: (_result, _err, {projectId, page = 0}) => [
                {
                    type: "v1/project/member/list/{projectId}",
                    id: `${projectId}-${page}`
                }
            ]
        }),
        //
        kickMemberFromProject: build.mutation<BaseResponse, { projectMemberId: string }>({
            query: ({projectMemberId}) => ({
                url: `v1/project/member/${projectMemberId}`,
                method: "DELETE"
            }),
            invalidatesTags: ["v1/project/member/list/{projectId}", "v1/workspace/activity/filter"]
        }),
        //
        joinProject: build.mutation<BaseResponse, { projectId: string }>({
            query: ({projectId}) => ({
                url: `v1/project/member/join/${projectId}`,
                method: "POST"
            }),
            invalidatesTags: ["v1/project/member/list/{projectId}", "v1/workspace/activity/filter", "v1/project/member/memberships/{workspaceId}", "v1/topic/list/project-memberships/{workspaceId}"]
        }),
        //
        leaveProject: build.mutation<BaseResponse, { projectId: string }>({
            query: ({projectId}) => ({
                url: `v1/project/member/leave/${projectId}`,
                method: "DELETE"
            }),
            invalidatesTags: ["v1/project/member/list/{projectId}", "v1/workspace/activity/filter", "v1/project/member/memberships/{workspaceId}", "v1/topic/list/project-memberships/{workspaceId}"]
        }),
        //
        addProjectMember: build.mutation<BaseResponse, AddProjectMemberRequest>({
            query: (req) => ({
                url: `v1/project/member`,
                method: "POST",
                body: req
            }),
            invalidatesTags: ["v1/project/member/list/{projectId}", "v1/workspace/activity/filter"]
        }),
        //
        retrieveMemberships: build.query<ProjectMembershipsResponse, { workspaceId: string }>({
            query: ({workspaceId}) => `v1/project/member/memberships/${workspaceId}`,
            providesTags: (_result, _err, {workspaceId}) => [
                {
                    type: "v1/project/member/memberships/{workspaceId}",
                    id: `${workspaceId}`
                }
            ]
        })
        //
    })
});

export const {
    useRetrieveProjectMembersQuery,
    useKickMemberFromProjectMutation,
    useJoinProjectMutation,
    useLeaveProjectMutation,
    useAddProjectMemberMutation,
    useRetrieveMembershipsQuery
} = projectMemberApi;

export const {
    endpoints: {retrieveProjectMembers, kickMemberFromProject, joinProject, leaveProject, addProjectMember, retrieveMemberships}
} = projectMemberApi;
