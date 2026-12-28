import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryStateMultiple
} from "@/hooks/useQueryState";
import type {ProjectDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery} from "@/store/api/topicListingApi";
import {popProjectPickerModalV2} from "@/store/slice/modalSlice";
import {useListsTasksOfMultipleProjects} from "../context/TaskListFilterBarContext";

export const useProjectFilterSelection = (workspaceId: string, activeProjectsOfAccount: ProjectDto[]) => {
    const dispatch = useAppDispatch();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const selectedProjectIds = useQueryState<string[]>("projectIdList", queryStateArrayParser);
    const selectedProjects = activeProjectsOfAccount.filter((project) => selectedProjectIds && selectedProjectIds.indexOf(project.projectId) != -1);
    const isEmpty = selectedProjects.length == 0;
    const selectedTopicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const {currentData: topicsOfActiveProjectsResponse} = useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery(
        workspaceId,
        {skip: !listsTasksOfMultipleProjects || selectedTopicIds == null || selectedTopicIds.length == 0}
    );
    const topicsOfActiveProjectsGroupedByProjectId = topicsOfActiveProjectsResponse?.data;

    const isTopicOfProjects = (topicId: string, projectIds: string[]) =>
        projectIds.some((projectId) => topicsOfActiveProjectsGroupedByProjectId?.[projectId]?.some((topic) => topic.topicId == topicId) == true);

    const onPick = (pickedList: ProjectDto[]) => {
        const pickedProjectIds = pickedList.map((project) => project.projectId);
        const selectedTopicIdsOfPickedProjects = pickedProjectIds.length == 0 ?
            selectedTopicIds :
            selectedTopicIds?.filter((topicId) => isTopicOfProjects(topicId, pickedProjectIds));
        setQueryStateMultiple(
            new Map([
                ["projectIdList", queryStateAnyToStringConverter(pickedProjectIds)],
                ["topicIds", queryStateAnyToStringConverter(selectedTopicIdsOfPickedProjects)]
            ])
        );
    };

    const popPicker = () => {
        dispatch(popProjectPickerModalV2({
            visible: true,
            workspaceId,
            multiple: true,
            modalData: activeProjectsOfAccount,
            initialSelectionOnMultiple: selectedProjects,
            onPick
        }));
    };

    return {isEmpty, selectedProjects, popPicker};
};
