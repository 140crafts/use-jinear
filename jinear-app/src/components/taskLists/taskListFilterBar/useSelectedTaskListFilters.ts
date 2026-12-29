import {useSetQueryStateMultiple} from "@/hooks/useQueryState";
import {useSearchParams} from "react-router-dom";
import {useListsTasksOfMultipleProjects} from "./context/TaskListFilterBarContext";
import {CUSTOM_FIELD_FILTERS_QUERY_STATE_KEY} from "./customFieldFilter/useCustomFieldFilters";
import {useCustomFieldFiltersOfFilterBar} from "./customFieldFilter/useCustomFieldFiltersOfFilterBar";

export const FILTER_QUERY_STATE_KEYS = [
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
    const {customFieldFilters} = useCustomFieldFiltersOfFilterBar();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const filterQueryStateKeys = listsTasksOfMultipleProjects ? [...FILTER_QUERY_STATE_KEYS, "projectIdList"] : FILTER_QUERY_STATE_KEYS;

    const isFilterSelected = (queryStateKey: string) => Boolean(searchParams.get(queryStateKey));

    const clearFilters = () => {
        const queryStateKeysToClear = [...filterQueryStateKeys, CUSTOM_FIELD_FILTERS_QUERY_STATE_KEY, "page", "hasPreciseFromDate", "hasPreciseToDate"];
        setQueryStateMultiple(new Map(queryStateKeysToClear.map((queryStateKey) => [queryStateKey, undefined])));
    };

    const isAnyFilterSelected = filterQueryStateKeys.some(isFilterSelected) || customFieldFilters.length != 0;

    return {isFilterSelected, isAnyFilterSelected, clearFilters};
};
