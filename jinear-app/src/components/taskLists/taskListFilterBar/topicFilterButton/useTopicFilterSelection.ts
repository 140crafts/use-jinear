import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {TopicDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useSearchProjectTopicsQuery} from "@/store/api/topicListingApi";
import {popTopicPickerModal} from "@/store/slice/modalSlice";
import {useListsTasksOfMultipleProjects, useProject, useWorkspace} from "../context/TaskListFilterBarContext";

export const useTopicFilterSelection = () => {
    const dispatch = useAppDispatch();
    const workspace = useWorkspace();
    const project = useProject();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const setQueryState = useSetQueryState();
    const selectedTopicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const isEmpty = selectedTopicIds == null || selectedTopicIds.length == 0;

    const {data: searchResponse} = useSearchProjectTopicsQuery(
        {projectId: project?.projectId || "", nameOrTag: ""},
        {skip: project == null || listsTasksOfMultipleProjects}
    );
    const selectedTopics = searchResponse?.data.filter(
        (topic) => selectedTopicIds && selectedTopicIds.indexOf(topic.topicId) != -1
    );

    const onPick = (pickedList: TopicDto[]) => {
        const pickedIds = pickedList.map((topic) => topic.topicId);
        setQueryState("topicIds", queryStateAnyToStringConverter(pickedIds));
    };

    const popPicker = () => {
        dispatch(
            popTopicPickerModal({
                visible: true,
                project,
                workspace,
                multiple: true,
                initialSelectionOnMultiple: selectedTopics,
                onPick
            })
        );
    };

    return {isEmpty, selectedTopics, popPicker};
};
