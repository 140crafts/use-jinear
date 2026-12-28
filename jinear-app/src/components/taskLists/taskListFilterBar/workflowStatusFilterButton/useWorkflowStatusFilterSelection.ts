import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {popProjectWorkflowStatusPickerModal} from "@/store/slice/modalSlice";
import {useListsTasksOfMultipleProjects, useProject} from "../context/TaskListFilterBarContext";

export const useWorkflowStatusFilterSelection = () => {
    const dispatch = useAppDispatch();
    const project = useProject();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const setQueryState = useSetQueryState();
    const selectedWorkflowStatusIds = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser);
    const isEmpty = selectedWorkflowStatusIds == null || selectedWorkflowStatusIds.length == 0;

    const {data: projectWorkflowStatusListResponse} = useRetrieveAllFromProjectQuery(
        {projectId: project?.projectId || ""},
        {skip: project == null || listsTasksOfMultipleProjects}
    );

    const notStartedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.NOT_STARTED || [];
    const startedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.STARTED || [];
    const completedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.COMPLETED || [];
    const cancelledStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.CANCELLED || [];
    const backlogStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.BACKLOG || [];
    const allStatuses = [...notStartedStatuses, ...startedStatuses, ...completedStatuses, ...cancelledStatuses, ...backlogStatuses];

    const selectedWorkflowStatuses = allStatuses.filter(
        (tws) => selectedWorkflowStatusIds && selectedWorkflowStatusIds.indexOf(tws.projectWorkflowStatusId) != -1
    );

    const onPick = (pickedList: ProjectWorkflowStatusDto[]) => {
        const pickedIds = pickedList.map((tws) => tws.projectWorkflowStatusId);
        setQueryState("workflowStatusIdList", queryStateAnyToStringConverter(pickedIds));
    };

    const popPicker = () => {
        dispatch(
            popProjectWorkflowStatusPickerModal({
                visible: true,
                projectId: project?.projectId,
                multiple: true,
                initialSelectionOnMultiple: selectedWorkflowStatuses,
                onPick,
            })
        );
    };

    return {isEmpty, selectedWorkflowStatuses, popPicker};
};
