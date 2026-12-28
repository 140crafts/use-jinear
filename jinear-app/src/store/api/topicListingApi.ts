import type {
  RetrieveTopicListRequest,
  TopicListingResponse,
  TopicSearchResponse,
  TopicsGroupedByProjectIdResponse,
} from "@/model/be/jinear-core";
import { api } from "./api";

interface ISearchProjectTopics {
  projectId: string;
  nameOrTag: string;
}

export const topicListingApi = api.injectEndpoints({
  endpoints: (build) => ({
    retrieveProjectTopics: build.query<TopicListingResponse, string>({
      query: (projectId: string) => `v1/topic/list/${projectId}`,
      providesTags: (_result, _err, projectId) => [
        {
          type: "v1/topic/list/{projectId}",
          id: projectId,
        },
      ],
    }),
    //
    retrieveExactProjectTopics: build.query<TopicSearchResponse, { projectId: string; body: RetrieveTopicListRequest }>({
      query: (req: { projectId: string; body: RetrieveTopicListRequest }) => ({
        url: `v1/topic/list/${req.projectId}/retrieve-exact`,
        method: "POST",
        body: req.body,
      }),
      providesTags: (_result, _err, req) => [
        {
          type: "v1/topic/list/{projectId}/retrieve-exact",
          id: `${JSON.stringify(req)}`,
        },
      ],
    }),
    //
    searchProjectTopics: build.query<TopicSearchResponse, ISearchProjectTopics>({
      query: ({ projectId, nameOrTag = "" }: ISearchProjectTopics) =>
        `v1/topic/list/${projectId}/search?nameOrTag=${encodeURI(nameOrTag)}`,
      providesTags: (_result, _err, req) => [
        {
          type: "v1/topic/list/{projectId}/search",
          id: `${req.projectId}-${req.nameOrTag}`,
        },
      ],
    }),
    //
    retrieveTopicsOfAccountActiveProjectsGroupedByProjectId: build.query<TopicsGroupedByProjectIdResponse, string>({
      query: (workspaceId: string) => `v1/topic/list/project-memberships/${workspaceId}`,
      providesTags: (_result, _err, workspaceId) => [
        {
          type: "v1/topic/list/project-memberships/{workspaceId}",
          id: workspaceId,
        },
      ],
    }),
  }),
});

export const {
  useRetrieveProjectTopicsQuery,
  useRetrieveExactProjectTopicsQuery,
  useSearchProjectTopicsQuery,
  useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery,
} = topicListingApi;

export const {
  endpoints: {
    retrieveProjectTopics,
    retrieveExactProjectTopics,
    searchProjectTopics,
    retrieveTopicsOfAccountActiveProjectsGroupedByProjectId,
  },
} = topicListingApi;
