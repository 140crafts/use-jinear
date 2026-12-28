import {useSetQueryStateMultiple} from "@/hooks/useQueryState";
import {useSearchParams} from "react-router-dom";
import {useListsTasksOfMultipleProjects} from "./context/TaskListFilterBarContext";

const FILTER_QUERY_STATE_KEYS = [
    "topicIds",
    "ownerIds",
    "assigneeIds",
    "collaboratorIds",
    "workflowStatusIdList",
    "workflowStateGroups",
    "timespanStart",
    "timespanEnd"
];

export const useSelectedTaskListFilters = () => {
    const [searchParams] = useSearchParams();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const filterQueryStateKeys = listsTasksOfMultipleProjects ? [...FILTER_QUERY_STATE_KEYS, "projectIdList"] : FILTER_QUERY_STATE_KEYS;

    const isFilterSelected = (queryStateKey: string) => Boolean(searchParams.get(queryStateKey));

    const clearFilters = () => {
        const queryStateKeysToClear = [...filterQueryStateKeys, "page", "hasPreciseFromDate", "hasPreciseToDate"];
        setQueryStateMultiple(new Map(queryStateKeysToClear.map((queryStateKey) => [queryStateKey, undefined])));
    };

    return {isFilterSelected, isAnyFilterSelected: filterQueryStateKeys.some(isFilterSelected), clearFilters};
};
