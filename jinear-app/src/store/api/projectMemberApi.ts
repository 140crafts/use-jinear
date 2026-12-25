import type {
    AddProjectMemberRequest,
    BaseResponse,
    CurrentAccountProjectMembershipsResponse,
    ProjectMemberListingResponse,
    ProjectMembershipReorderRequest
} from "@/model/be/jinear-core";
import {placeMembershipWithChangedStar, sortMembershipsByProjectIds} from "@/util/projectMembershipOrder";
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
        retrieveMemberships: build.query<CurrentAccountProjectMembershipsResponse, { workspaceId: string }>({
            query: ({workspaceId}) => `v1/project/member/memberships/${workspaceId}`,
            providesTags: (_result, _err, {workspaceId}) => [
                {
                    type: "v1/project/member/memberships/{workspaceId}",
                    id: `${workspaceId}`
                }
            ]
        }),
        //
        changeStarOfProject: build.mutation<BaseResponse, { workspaceId: string; projectId: string; isStarred: boolean }>({
            query: ({projectId, isStarred}) => ({
                url: `v1/project/member/star/${projectId}`,
                method: isStarred ? "PUT" : "DELETE"
            }),
            invalidatesTags: (_result, _err, {workspaceId}) => [{type: "v1/project/member/memberships/{workspaceId}", id: workspaceId}],
            onQueryStarted: async ({workspaceId, projectId, isStarred}, {dispatch, queryFulfilled}) => {
                const patchResult = dispatch(
                    projectMemberApi.util.updateQueryData("retrieveMemberships", {workspaceId}, (draft) => {
                        draft.data = placeMembershipWithChangedStar(draft.data, projectId, isStarred);
                    })
                );
                await queryFulfilled.catch(patchResult.undo);
            }
        }),
        //
        reorderMemberships: build.mutation<BaseResponse, ProjectMembershipReorderRequest>({
            query: (body) => ({
                url: `v1/project/member/memberships/reorder`,
                method: "PUT",
                body
            }),
            invalidatesTags: (_result, _err, {workspaceId}) => [{type: "v1/project/member/memberships/{workspaceId}", id: workspaceId}],
            onQueryStarted: async ({workspaceId, orderedProjectIds}, {dispatch, queryFulfilled}) => {
                const patchResult = dispatch(
                    projectMemberApi.util.updateQueryData("retrieveMemberships", {workspaceId}, (draft) => {
                        draft.data = sortMembershipsByProjectIds(draft.data, orderedProjectIds);
                    })
                );
                await queryFulfilled.catch(patchResult.undo);
            }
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
    useRetrieveMembershipsQuery,
    useChangeStarOfProjectMutation,
    useReorderMembershipsMutation
} = projectMemberApi;

export const {
    endpoints: {
        retrieveProjectMembers,
        kickMemberFromProject,
        joinProject,
        leaveProject,
        addProjectMember,
        retrieveMemberships,
        changeStarOfProject,
        reorderMemberships
    }
} = projectMemberApi;
