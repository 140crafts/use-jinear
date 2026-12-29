import {
    queryStateDateToIsoDateConverter,
    queryStateObjectToJsonStringConverter,
    useSetQueryStateMultiple
} from "@/hooks/useQueryState";
import type {
    ProjectWorkflowStateGroup,
    TaskCustomFieldFilterRequest,
    TaskQuickFilterCriteriaRequest,
    TaskQuickFilterCustomFieldFilterRequest,
    TaskQuickFilterRelativeTimespan
} from "@/model/be/jinear-core";
import {useTypedSelector} from "@/store";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {endOfMonth, endOfWeek, parseISO, startOfMonth, startOfToday, startOfWeek} from "date-fns";
import {useSearchParams} from "react-router-dom";
import {useListsTasksOfMultipleProjects, useProject} from "../context/TaskListFilterBarContext";
import {CUSTOM_FIELD_FILTERS_QUERY_STATE_KEY} from "../customFieldFilter/useCustomFieldFilters";
import {useCustomFieldFiltersOfFilterBar} from "../customFieldFilter/useCustomFieldFiltersOfFilterBar";
import {FILTER_QUERY_STATE_KEYS} from "../useSelectedTaskListFilters";
import {areCustomFieldFiltersEqual} from "./customFieldFilterComparison";

const TIMESPAN_QUERY_STATE_KEYS = ["timespanStart", "timespanEnd"];
const QUERY_STATE_KEYS_THAT_BELONG_TO_TIMESPAN = ["hasPreciseFromDate", "hasPreciseToDate"];

const retrieveDatesOfRelativeTimespan = (relativeTimespan: TaskQuickFilterRelativeTimespan) => {
    const today = startOfToday();
    return relativeTimespan == "THIS_WEEK" ?
        {start: startOfWeek(today, {weekStartsOn: 1}), end: endOfWeek(today, {weekStartsOn: 1})} :
        {start: startOfMonth(today), end: endOfMonth(today)};
};

const retrieveDatesOfTimespan = ({relativeTimespan, timespanStart, timespanEnd}: TaskQuickFilterCriteriaRequest) => relativeTimespan ?
    retrieveDatesOfRelativeTimespan(relativeTimespan) :
    {start: timespanStart && new Date(timespanStart), end: timespanEnd && new Date(timespanEnd)};

const toComparableQueryState = (queryStateKey: string, queryState?: string | null) => {
    if (!queryState) {
        return undefined;
    }
    return TIMESPAN_QUERY_STATE_KEYS.includes(queryStateKey) ?
        queryStateDateToIsoDateConverter(parseISO(queryState)) :
        queryState.split(",").sort().join(",");
};

export const useQuickFilterSelection = () => {
    const [searchParams] = useSearchParams();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const project = useProject();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const {customFieldFilters, areFieldsLoading, removeFiltersOfUnavailableFields} = useCustomFieldFiltersOfFilterBar();
    const {data: projectWorkflowStatusListResponse} = useRetrieveAllFromProjectQuery(
        {projectId: project?.projectId || ""},
        {skip: project == null || listsTasksOfMultipleProjects}
    );

    const retrieveStatusIdsOfGroups = (workflowStateGroups: ProjectWorkflowStateGroup[]) => workflowStateGroups
        .flatMap((workflowStateGroup) => projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses[workflowStateGroup] ?? [])
        .map((projectWorkflowStatus) => projectWorkflowStatus.projectWorkflowStatusId);

    const addCurrentAccount = (accountIds?: string[] | null, includesCurrentAccount?: boolean | null) =>
        [...new Set([...(accountIds ?? []), ...(includesCurrentAccount && currentAccountId ? [currentAccountId] : [])])];

    const retrieveQueryStatesOf = (criteria: TaskQuickFilterCriteriaRequest) => {
        const workflowStateGroups = criteria.workflowStateGroups ?? [];
        const workflowStatusIds = criteria.workflowStatusIds ?? [];
        const listsOfIds: [string, string[]][] = [
            ["topicIds", criteria.topicIds ?? []],
            ["ownerIds", addCurrentAccount(criteria.ownerIds, criteria.ownersIncludeCurrentAccount)],
            ["assigneeIds", addCurrentAccount(criteria.assigneeIds, criteria.assigneesIncludeCurrentAccount)],
            ["collaboratorIds", addCurrentAccount(criteria.collaboratorIds, criteria.collaboratorsIncludeCurrentAccount)],
            listsTasksOfMultipleProjects ?
                ["workflowStateGroups", workflowStateGroups] :
                ["workflowStatusIdList", [...new Set([...workflowStatusIds, ...retrieveStatusIdsOfGroups(workflowStateGroups)])]]
        ];
        const queryStates = new Map<string, string | undefined>(listsOfIds
            .filter(([, ids]) => ids.length != 0)
            .map(([queryStateKey, ids]) => [queryStateKey, ids.join(",")]));
        const {start, end} = retrieveDatesOfTimespan(criteria);
        if (start || end) {
            queryStates.set("timespanStart", queryStateDateToIsoDateConverter(start));
            queryStates.set("timespanEnd", queryStateDateToIsoDateConverter(end));
        }
        return queryStates;
    };

    const toFilterOfCurrentAccount = ({accountsIncludeCurrentAccount, ...customFieldFilter}: TaskQuickFilterCustomFieldFilterRequest): TaskCustomFieldFilterRequest => ({
        ...customFieldFilter,
        accountIds: addCurrentAccount(customFieldFilter.accountIds, accountsIncludeCurrentAccount)
    });

    const retrieveCustomFieldFiltersOf = (criteria: TaskQuickFilterCriteriaRequest) =>
        removeFiltersOfUnavailableFields(criteria.customFieldFilters ?? []).map(toFilterOfCurrentAccount);

    const canBeSelected = (criteria: TaskQuickFilterCriteriaRequest) => {
        const queryStates = retrieveQueryStatesOf(criteria);
        const customFieldFiltersOfCriteria = retrieveCustomFieldFiltersOf(criteria);
        const waitsForCustomFields = areFieldsLoading && customFieldFiltersOfCriteria.length != 0;
        const hasGroupsWithoutStatus = Boolean(criteria.workflowStateGroups?.length)
            && !queryStates.has("workflowStatusIdList")
            && !queryStates.has("workflowStateGroups");
        const hasAnyFilter = queryStates.size != 0 || customFieldFiltersOfCriteria.length != 0;
        return hasAnyFilter && !waitsForCustomFields && !hasGroupsWithoutStatus;
    };

    const isSelected = (criteria: TaskQuickFilterCriteriaRequest) => canBeSelected(criteria)
        && [...retrieveQueryStatesOf(criteria)].every(([queryStateKey, queryState]) =>
            toComparableQueryState(queryStateKey, queryState) == toComparableQueryState(queryStateKey, searchParams.get(queryStateKey)))
        && retrieveCustomFieldFiltersOf(criteria).every((filterOfCriteria) =>
            customFieldFilters.some((customFieldFilter) => areCustomFieldFiltersEqual(customFieldFilter, filterOfCriteria)));

    const isTheWholeSelection = (criteria: TaskQuickFilterCriteriaRequest) => {
        const queryStates = retrieveQueryStatesOf(criteria);
        return isSelected(criteria)
            && FILTER_QUERY_STATE_KEYS.every((queryStateKey) => !searchParams.get(queryStateKey) || queryStates.has(queryStateKey))
            && customFieldFilters.length == retrieveCustomFieldFiltersOf(criteria).length;
    };

    const toggle = (criteria: TaskQuickFilterCriteriaRequest) => {
        const removesFilters = isSelected(criteria);
        const nextQueryStates = retrieveQueryStatesOf(criteria);
        const customFieldFiltersOfCriteria = retrieveCustomFieldFiltersOf(criteria);
        if (nextQueryStates.has("timespanStart")) {
            QUERY_STATE_KEYS_THAT_BELONG_TO_TIMESPAN.forEach((queryStateKey) => nextQueryStates.set(queryStateKey, undefined));
        }
        if (removesFilters) {
            nextQueryStates.forEach((_queryState, queryStateKey) => nextQueryStates.set(queryStateKey, undefined));
        }
        if (customFieldFiltersOfCriteria.length != 0) {
            const filtersOfOtherFields = customFieldFilters.filter(({taskCustomFieldId}) =>
                !customFieldFiltersOfCriteria.some((filterOfCriteria) => filterOfCriteria.taskCustomFieldId == taskCustomFieldId));
            const nextCustomFieldFilters = [...filtersOfOtherFields, ...(removesFilters ? [] : customFieldFiltersOfCriteria)];
            nextQueryStates.set(
                CUSTOM_FIELD_FILTERS_QUERY_STATE_KEY,
                nextCustomFieldFilters.length == 0 ? undefined : queryStateObjectToJsonStringConverter(nextCustomFieldFilters)
            );
        }
        setQueryStateMultiple(nextQueryStates);
    };

    return {canBeSelected, isSelected, isTheWholeSelection, toggle};
};
