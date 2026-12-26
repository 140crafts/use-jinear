import {queryStateArrayParser, useQueryState} from "@/hooks/useQueryState";
import {useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery} from "@/store/api/topicListingApi";

export const useMultipleProjectsTopicFilterSelection = (workspaceId: string) => {
    const selectedTopicIds = useQueryState<string[]>("topicIds", queryStateArrayParser) ?? [];
    const {currentData: topicsOfActiveProjectsResponse} = useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery(workspaceId);
    const topicsOfActiveProjectsGroupedByProjectId = topicsOfActiveProjectsResponse?.data;
    const selectedTopics = Object.values(topicsOfActiveProjectsGroupedByProjectId ?? {}).flat().filter(
        (topic) => selectedTopicIds.indexOf(topic.topicId) != -1
    );

    return {selectedTopicIds, selectedTopics, topicsOfActiveProjectsGroupedByProjectId};
};
