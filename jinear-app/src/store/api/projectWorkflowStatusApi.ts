import type {
  BaseResponse,
  InitializeProjectWorkflowStatusRequest,
  ProjectWorkflowStatusDto,
  ProjectWorkflowStatusIconAndIconColorChangeRequest,
  ProjectWorkflowStatusListingResponse,
  ProjectWorkflowStatusReorderRequest,
} from "@/model/be/jinear-core";
import { api } from "./api";

export const projectWorkflowStatusApi = api.injectEndpoints({
  endpoints: (build) => ({
    retrieveAllFromProject: build.query<
      ProjectWorkflowStatusListingResponse,
      {
        projectId: string;
      }
    >({
      query: (req: { projectId: string }) => `v1/project/workflow-status/${req.projectId}/list`,
      providesTags: (_result, _err, req) => [
        {
          type: "v1/project/workflow-status/{projectId}/list",
          id: `${req.projectId}`,
        },
      ],
    }),

    initializeProjectWorkflowStatus: build.mutation<
      BaseResponse,
      {
        projectId: string;
        initializeProjectWorkflowStatusRequest: InitializeProjectWorkflowStatusRequest;
      }
    >({
      query: (request: { projectId: string; initializeProjectWorkflowStatusRequest: InitializeProjectWorkflowStatusRequest }) => ({
        url: `v1/project/workflow-status/${request.projectId}`,
        method: "POST",
        body: request.initializeProjectWorkflowStatusRequest,
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/project/workflow-status/{projectId}/list", id: req.projectId }],
    }),

    removeProjectWorkflowStatus: build.mutation<
      BaseResponse,
      {
        projectId: string;
        projectWorkflowStatusId: string;
      }
    >({
      query: (request: { projectId: string; projectWorkflowStatusId: string }) => ({
        url: `v1/project/workflow-status/${request.projectId}/${request.projectWorkflowStatusId}`,
        method: "DELETE",
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/project/workflow-status/{projectId}/list", id: req.projectId }],
    }),

    changeProjectWorkflowStatusName: build.mutation<
      BaseResponse,
      {
        projectId: string;
        projectWorkflowStatusId: string;
        name: string;
      }
    >({
      query: (request: { projectId: string; projectWorkflowStatusId: string; name: string }) => ({
        url: `v1/project/workflow-status/${request.projectId}/${request.projectWorkflowStatusId}`,
        method: "PUT",
        body: request,
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/project/workflow-status/{projectId}/list", id: req.projectId }],
    }),

    changeProjectWorkflowStatusIconAndIconColor: build.mutation<
      BaseResponse,
      {
        projectId: string;
        projectWorkflowStatusId: string;
        projectWorkflowStatusIconAndIconColorChangeRequest: ProjectWorkflowStatusIconAndIconColorChangeRequest;
      }
    >({
      query: (request: {
        projectId: string;
        projectWorkflowStatusId: string;
        projectWorkflowStatusIconAndIconColorChangeRequest: ProjectWorkflowStatusIconAndIconColorChangeRequest;
      }) => ({
        url: `v1/project/workflow-status/${request.projectId}/${request.projectWorkflowStatusId}/icon`,
        method: "PUT",
        body: request.projectWorkflowStatusIconAndIconColorChangeRequest,
      }),
      invalidatesTags: (_result, _err, req) => [
        { type: "v1/project/workflow-status/{projectId}/list", id: req.projectId },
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
        projectId: string;
        projectWorkflowStatusId: string;
        replaceWithProjectWorkflowStatusId: string;
      }
    >({
      query: (request: { projectId: string; projectWorkflowStatusId: string; replaceWithProjectWorkflowStatusId: string }) => ({
        url: `v1/project/workflow-status/${request.projectId}/change-order/${request.projectWorkflowStatusId}/with/${request.replaceWithProjectWorkflowStatusId}`,
        method: "PUT",
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/project/workflow-status/{projectId}/list", id: req.projectId }],
    }),

    reorderProjectWorkflowStatuses: build.mutation<
      BaseResponse,
      {
        projectId: string;
        projectWorkflowStatusReorderRequest: ProjectWorkflowStatusReorderRequest;
      }
    >({
      query: (request: { projectId: string; projectWorkflowStatusReorderRequest: ProjectWorkflowStatusReorderRequest }) => ({
        url: `v1/project/workflow-status/${request.projectId}/reorder`,
        method: "PUT",
        body: request.projectWorkflowStatusReorderRequest,
      }),
      invalidatesTags: (_result, _err, req) => [{ type: "v1/project/workflow-status/{projectId}/list", id: req.projectId }],
      async onQueryStarted({ projectId, projectWorkflowStatusReorderRequest }, { dispatch, queryFulfilled }) {
        const { workflowStateGroup, orderedProjectWorkflowStatusIds } = projectWorkflowStatusReorderRequest;
        const patchResult = dispatch(
          projectWorkflowStatusApi.util.updateQueryData("retrieveAllFromProject", { projectId }, (draft) => {
            const statuses = draft.data?.groupedProjectWorkflowStatuses?.[workflowStateGroup];
            if (!statuses) {
              return;
            }
            const statusMap = new Map<string, ProjectWorkflowStatusDto>(
              statuses.map((status) => [status.projectWorkflowStatusId, status])
            );
            const reordered = orderedProjectWorkflowStatusIds
              .map((projectWorkflowStatusId) => statusMap.get(projectWorkflowStatusId))
              .filter((status): status is ProjectWorkflowStatusDto => status != null);
            if (reordered.length != statuses.length) {
              return;
            }
            reordered.forEach((status, index) => {
              status.order = index;
            });
            draft.data.groupedProjectWorkflowStatuses[workflowStateGroup] = reordered;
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
  useRetrieveAllFromProjectQuery,
  useInitializeProjectWorkflowStatusMutation,
  useRemoveProjectWorkflowStatusMutation,
  useChangeProjectWorkflowStatusNameMutation,
  useChangeProjectWorkflowStatusIconAndIconColorMutation,
  useChangeOrderMutation,
  useReorderProjectWorkflowStatusesMutation,
} = projectWorkflowStatusApi;

export const {
  endpoints: {
    retrieveAllFromProject,
    initializeProjectWorkflowStatus,
    removeProjectWorkflowStatus,
    changeProjectWorkflowStatusName,
    changeProjectWorkflowStatusIconAndIconColor,
    changeOrder,
    reorderProjectWorkflowStatuses,
  },
} = projectWorkflowStatusApi;
