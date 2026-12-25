import type {
    BaseResponse,
    TeamInitializeRequest,
    TeamListingResponse,
    TeamNameUpdateRequest,
    TeamResponse,
    TeamStateType,
    TeamTaskVisibilityType,
} from "@/model/be/jinear-core";
import {api, tagTypes} from "./api";

export const teamApi = api.injectEndpoints({
    endpoints: (build) => ({
        initializeTeam: build.mutation<TeamResponse, TeamInitializeRequest>({
            query: (body: TeamInitializeRequest) => ({
                url: `v1/team`,
                method: "POST",
                body,
            }),
            invalidatesTags: [
                "v1/team/from-workspace/{workspaceId}",
                "v1/workspace/activity/filter",
                "v1/team/member/list/{teamId}",
                "v1/team/member/memberships/{workspaceId}",
                "v1/topic/list/team-memberships/{workspaceId}",
            ],
        }),
        //
        retrieveWorkspaceTeams: build.query<TeamListingResponse, string>({
            query: (workspaceId: string) => `v1/team/from-workspace/${workspaceId}`,
            providesTags: (_result, _err, workspaceId) => [
                {
                    type: "v1/team/from-workspace/{workspaceId}",
                    id: workspaceId,
                },
            ],
        }),
        //
        updateTeamTaskVisibilityType: build.mutation<TeamResponse, {
            teamId: string;
            taskVisibilityType: TeamTaskVisibilityType
        }>({
            query: ({teamId, taskVisibilityType}) => ({
                url: `v1/team/${teamId}/task-visibility-type/${taskVisibilityType}`,
                method: "PUT",
            }),
            invalidatesTags: tagTypes,
        }),
        //
        updateTeamName: build.mutation<BaseResponse, { teamId: string; body: TeamNameUpdateRequest }>({
            query: ({teamId, body}) => ({
                url: `v1/team/${teamId}/name`,
                method: "PUT",
                body,
            }),
            invalidatesTags: tagTypes,
        }),
        //
        updateTeamState: build.mutation<TeamResponse, { teamId: string; teamState: TeamStateType }>({
            query: ({teamId, teamState}) => ({
                url: `v1/team/${teamId}/team-state/${teamState}`,
                method: "PUT",
            }),
            invalidatesTags: tagTypes,
        }),
        //
    }),
});

export const {
    useInitializeTeamMutation,
    useRetrieveWorkspaceTeamsQuery,
    useUpdateTeamTaskVisibilityTypeMutation,
    useUpdateTeamNameMutation,
    useUpdateTeamStateMutation,
} = teamApi;

export const {
    endpoints: {initializeTeam, retrieveWorkspaceTeams, updateTeamTaskVisibilityType, updateTeamName, updateTeamState},
} = teamApi;
