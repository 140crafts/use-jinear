import type {
  WorkspaceActivityChangedDomainsResponse,
  WorkspaceActivityFilterRequest,
  WorkspaceActivityListResponse,
} from "@/model/be/jinear-core";
import { api } from "./api";

const CHANGED_DOMAINS_REQUEST_TIMEOUT_MS = 15_000;

export const workspaceActivityApi = api.injectEndpoints({
  endpoints: (build) => ({
    filterWorkspaceActivities: build.query<WorkspaceActivityListResponse, WorkspaceActivityFilterRequest>({
      query: (req) => ({ url: `v1/workspace/activity/filter`, method: "POST", body: req }),
      providesTags: (_result, _err, req) => [
        {
          type: "v1/workspace/activity/filter",
          id: `${JSON.stringify(req)}`,
        },
      ],
    }),
    //
    retrieveWorkspaceActivityChangedDomains: build.mutation<
      WorkspaceActivityChangedDomainsResponse,
      { workspaceId: string; cursor?: string }
    >({
      query: ({ workspaceId, cursor }) => ({
        url: `v1/workspace/activity/changed-domains/${workspaceId}`,
        method: "GET",
        params: cursor ? { cursor } : undefined,
        timeout: CHANGED_DOMAINS_REQUEST_TIMEOUT_MS,
      }),
    }),
    //
  }),
});

export const { useFilterWorkspaceActivitiesQuery, useRetrieveWorkspaceActivityChangedDomainsMutation } = workspaceActivityApi;

export const {
  endpoints: { filterWorkspaceActivities, retrieveWorkspaceActivityChangedDomains },
} = workspaceActivityApi;
