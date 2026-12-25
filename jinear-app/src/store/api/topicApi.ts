import type { BaseResponse, TopicInitializeRequest, TopicResponse, TopicUpdateRequest } from "@/model/be/jinear-core";
import { api } from "./api";

export const topicApi = api.injectEndpoints({
  endpoints: (build) => ({
    retrieveTopic: build.query<TopicResponse, string>({
      query: (topicId: string) => `v1/topic/${topicId}`,
      providesTags: (_result, _err, topicId) => [
        {
          type: "v1/topic/{topicId}",
          id: topicId,
        },
      ],
    }),
    //
    retrieveTopicByTag: build.query<
      TopicResponse,
      {
        topicTag: string;
        workspaceId: string;
        projectId: string;
      }
    >({
      query: (req: { topicTag: string; workspaceId: string; projectId: string }) =>
        `v1/topic/tag/${req.topicTag}/workspace/${req.workspaceId}/project/${req.projectId}`,
      providesTags: (_result, _err, req: { topicTag: string; workspaceId: string; projectId: string }) => [
        {
          type: "v1/topic/tag/{topicTag}/workspace/{workspaceId}/project/{projectId}",
          id: `${req.topicTag}-${req.workspaceId}-${req.projectId}`,
        },
      ],
    }),
    //
    initializeTopic: build.mutation<TopicResponse, TopicInitializeRequest>({
      query: (request: TopicInitializeRequest) => ({
        url: `v1/topic`,
        method: "POST",
        body: request,
      }),
      invalidatesTags: (_result, _err, req) => [
        { type: "v1/topic/list/{projectId}", id: req.projectId },
        "v1/topic/list/{projectId}/search",
        "v1/workspace/activity/filter",
        "v1/topic/list/{projectId}/retrieve-exact",
        "v1/topic/list/project-memberships/{workspaceId}",
      ],
    }),
    //
    updateTopic: build.mutation<TopicResponse, TopicUpdateRequest>({
      query: (request: TopicUpdateRequest) => ({
        url: `v1/topic`,
        method: "PUT",
        body: request,
      }),
      invalidatesTags: [
        "v1/topic/list/{projectId}",
        "v1/topic/{topicId}",
        "v1/topic/tag/{topicTag}/workspace/{workspaceId}/project/{projectId}",
        "v1/topic/list/{projectId}/search",
        "v1/topic/list/{projectId}/retrieve-exact",
        "v1/topic/list/project-memberships/{workspaceId}",
      ],
    }),
    //
    deleteTopic: build.mutation<BaseResponse, string>({
      query: (topicId: string) => ({
        url: `v1/topic/${topicId}`,
        method: "DELETE",
      }),
      invalidatesTags: [
        "v1/topic/list/{projectId}",
        "v1/topic/list/{projectId}/search",
        "v1/topic/tag/{topicTag}/workspace/{workspaceId}/project/{projectId}",
        "v1/workspace/activity/filter",
        "v1/topic/list/{projectId}/retrieve-exact",
        "v1/topic/list/project-memberships/{workspaceId}",
      ],
    }),
    //
  }),
});

export const {
  useRetrieveTopicQuery,
  useRetrieveTopicByTagQuery,
  useInitializeTopicMutation,
  useUpdateTopicMutation,
  useDeleteTopicMutation,
} = topicApi;

export const {
  endpoints: { retrieveTopic, retrieveTopicByTag, initializeTopic, updateTopic, deleteTopic },
} = topicApi;
