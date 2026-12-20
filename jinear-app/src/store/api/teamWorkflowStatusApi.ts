import type {
  BaseResponse,
  InitializeTeamWorkflowStatusRequest,
  TeamWorkflowStatusDto,
  TeamWorkflowStatusIconAndIconColorChangeRequest,
  TeamWorkflowStatusListingResponse,
  TeamWorkflowStatusReorderRequest,
} from "@/model/be/jinear-core";
import { api } from "./api";

export const teamWorkflowStatusApi = api.injectEndpoints({
  endpoints: (build) => ({
    retrieveAllFromTeam: build.query<
      TeamWorkflowStatusListingResponse,
      {
        teamId: string;
      }
    >({
      query: (req: { teamId: string }) => `v1/team/workflow-status/${req.teamId}/list`,
      providesTags: (_result, _err, req) => [
        {
          type: "v1/team/workflow-status/{teamId}/list",
          id: `${req.teamId}`,
        },
      ],
    }),

    initializeTeamWorkflowStatus: build.mutation<
      BaseResponse,
      {
        teamId: string;
        initializeTeamWorkflowStatusRequest: InitializeTeamWorkflowStatusRequest;
      }
    >({
      query: (request: { teamId: string; initializeTeamWorkflowStatusRequest: InitializeTeamWorkflowStatusRequest }) => ({
        url: `v1/team/workflow-status/${request.teamId}`,
        method: "POST",
        body: request.initializeTeamWorkflowStatusRequest,
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/team/workflow-status/{teamId}/list", id: req.teamId }],
    }),

    removeTeamWorkflowStatus: build.mutation<
      BaseResponse,
      {
        teamId: string;
        teamWorkflowStatusId: string;
      }
    >({
      query: (request: { teamId: string; teamWorkflowStatusId: string }) => ({
        url: `v1/team/workflow-status/${request.teamId}/${request.teamWorkflowStatusId}`,
        method: "DELETE",
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/team/workflow-status/{teamId}/list", id: req.teamId }],
    }),

    changeTeamWorkflowStatusName: build.mutation<
      BaseResponse,
      {
        teamId: string;
        teamWorkflowStatusId: string;
        name: string;
      }
    >({
      query: (request: { teamId: string; teamWorkflowStatusId: string; name: string }) => ({
        url: `v1/team/workflow-status/${request.teamId}/${request.teamWorkflowStatusId}`,
        method: "PUT",
        body: request,
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/team/workflow-status/{teamId}/list", id: req.teamId }],
    }),

    changeTeamWorkflowStatusIconAndIconColor: build.mutation<
      BaseResponse,
      {
        teamId: string;
        teamWorkflowStatusId: string;
        teamWorkflowStatusIconAndIconColorChangeRequest: TeamWorkflowStatusIconAndIconColorChangeRequest;
      }
    >({
      query: (request: {
        teamId: string;
        teamWorkflowStatusId: string;
        teamWorkflowStatusIconAndIconColorChangeRequest: TeamWorkflowStatusIconAndIconColorChangeRequest;
      }) => ({
        url: `v1/team/workflow-status/${request.teamId}/${request.teamWorkflowStatusId}/icon`,
        method: "PUT",
        body: request.teamWorkflowStatusIconAndIconColorChangeRequest,
      }),
      invalidatesTags: (_result, _err, req) => [
        { type: "v1/team/workflow-status/{teamId}/list", id: req.teamId },
        "v1/task/from-workspace/{workspaceName}/{taskTag}",
        "v1/task/list/filter",
        "v1/task/search/${workspaceId}",
        "v1/workspace/search",
        "v1/calendar/event/filter",
        "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
      ],
    }),

    changeOrder: build.mutation<
      BaseResponse,
      {
        teamId: string;
        teamWorkflowStatusId: string;
        replaceWithTeamWorkflowStatusId: string;
      }
    >({
      query: (request: { teamId: string; teamWorkflowStatusId: string; replaceWithTeamWorkflowStatusId: string }) => ({
        url: `v1/team/workflow-status/${request.teamId}/change-order/${request.teamWorkflowStatusId}/with/${request.replaceWithTeamWorkflowStatusId}`,
        method: "PUT",
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/team/workflow-status/{teamId}/list", id: req.teamId }],
    }),

    reorderTeamWorkflowStatuses: build.mutation<
      BaseResponse,
      {
        teamId: string;
        teamWorkflowStatusReorderRequest: TeamWorkflowStatusReorderRequest;
      }
    >({
      query: (request: { teamId: string; teamWorkflowStatusReorderRequest: TeamWorkflowStatusReorderRequest }) => ({
        url: `v1/team/workflow-status/${request.teamId}/reorder`,
        method: "PUT",
        body: request.teamWorkflowStatusReorderRequest,
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/team/workflow-status/{teamId}/list", id: req.teamId }],
      async onQueryStarted({ teamId, teamWorkflowStatusReorderRequest }, { dispatch, queryFulfilled }) {
        const { workflowStateGroup, orderedTeamWorkflowStatusIds } = teamWorkflowStatusReorderRequest;
        const patchResult = dispatch(
          teamWorkflowStatusApi.util.updateQueryData("retrieveAllFromTeam", { teamId }, (draft) => {
            const statuses = draft.data?.groupedTeamWorkflowStatuses?.[workflowStateGroup];
            if (!statuses) {
              return;
            }
            const statusMap = new Map<string, TeamWorkflowStatusDto>(
              statuses.map((status) => [status.teamWorkflowStatusId, status])
            );
            const reordered = orderedTeamWorkflowStatusIds
              .map((teamWorkflowStatusId) => statusMap.get(teamWorkflowStatusId))
              .filter((status): status is TeamWorkflowStatusDto => status != null);
            if (reordered.length != statuses.length) {
              return;
            }
            reordered.forEach((status, index) => {
              status.order = index;
            });
            draft.data.groupedTeamWorkflowStatuses[workflowStateGroup] = reordered;
          })
        );
        try {
          await queryFulfilled;
        } catch {
          patchResult.undo();
        }
      },
    }),
  }),
});

export const {
  useRetrieveAllFromTeamQuery,
  useInitializeTeamWorkflowStatusMutation,
  useRemoveTeamWorkflowStatusMutation,
  useChangeTeamWorkflowStatusNameMutation,
  useChangeTeamWorkflowStatusIconAndIconColorMutation,
  useChangeOrderMutation,
  useReorderTeamWorkflowStatusesMutation,
} = teamWorkflowStatusApi;

export const {
  endpoints: {
    retrieveAllFromTeam,
    initializeTeamWorkflowStatus,
    removeTeamWorkflowStatus,
    changeTeamWorkflowStatusName,
    changeTeamWorkflowStatusIconAndIconColor,
    changeOrder,
    reorderTeamWorkflowStatuses,
  },
} = teamWorkflowStatusApi;
