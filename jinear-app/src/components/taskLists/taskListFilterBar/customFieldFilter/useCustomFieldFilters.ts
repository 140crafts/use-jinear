import {
    queryStateJsonObjectParser,
    queryStateObjectToJsonStringConverter,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {TaskCustomFieldFilterRequest} from "@/model/be/jinear-core";
import {
    useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery,
    useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery
} from "@/store/api/taskCustomFieldApi";

export const CUSTOM_FIELD_FILTERS_QUERY_STATE_KEY = "customFieldFilters";

interface CustomFieldFiltersArguments {
    workspaceId?: string;
    projectIdOrUndefinedForWorkspaceFieldsOnly?: string;
}

const queryStateCustomFieldFiltersParser = (value?: string) => {
    const customFieldFilters = queryStateJsonObjectParser<TaskCustomFieldFilterRequest[]>(value);
    return Array.isArray(customFieldFilters) ? customFieldFilters : undefined;
};

export const useCustomFieldFilters = ({workspaceId, projectIdOrUndefinedForWorkspaceFieldsOnly}: CustomFieldFiltersArguments) => {
    const setQueryState = useSetQueryState();
    const customFieldFiltersInUrl = useQueryState(CUSTOM_FIELD_FILTERS_QUERY_STATE_KEY, queryStateCustomFieldFiltersParser) ?? [];
    const {
        currentData: workspaceAndProjectFieldsCombinedResponse,
        isFetching: isFetchingWorkspaceAndProjectFields
    } = useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery(
        {projectId: projectIdOrUndefinedForWorkspaceFieldsOnly ?? ""},
        {skip: projectIdOrUndefinedForWorkspaceFieldsOnly == null}
    );
    const {
        currentData: workspaceFieldsOnlyResponse,
        isFetching: isFetchingWorkspaceFieldsOnly
    } = useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery(
        {workspaceId: workspaceId ?? ""},
        {skip: workspaceId == null || projectIdOrUndefinedForWorkspaceFieldsOnly != null}
    );

    const availableFields = (workspaceAndProjectFieldsCombinedResponse ?? workspaceFieldsOnlyResponse)?.data;
    const filterableFields = availableFields?.filter((taskCustomField) => taskCustomField.fieldType != "TEXT");
    const areFieldsLoading = availableFields == null && (isFetchingWorkspaceAndProjectFields || isFetchingWorkspaceFieldsOnly);

    const removeFiltersOfUnavailableFields = <FILTER extends { taskCustomFieldId: string }>(filters: FILTER[]) => filterableFields == null ?
        filters :
        filters.filter(({taskCustomFieldId}) =>
            filterableFields.some((filterableField) => filterableField.taskCustomFieldId == taskCustomFieldId));

    // The backend refuses the whole request when a field is deleted or belongs to another project.
    const customFieldFilters = removeFiltersOfUnavailableFields(customFieldFiltersInUrl);

    const setCustomFieldFilters = (nextCustomFieldFilters: TaskCustomFieldFilterRequest[]) => {
        setQueryState(
            CUSTOM_FIELD_FILTERS_QUERY_STATE_KEY,
            nextCustomFieldFilters.length == 0 ? undefined : queryStateObjectToJsonStringConverter(nextCustomFieldFilters)
        );
    };

    const retrieveFilterOfField = (taskCustomFieldId: string) =>
        customFieldFilters.find((customFieldFilter) => customFieldFilter.taskCustomFieldId == taskCustomFieldId);

    const removeFilterOfField = (taskCustomFieldId: string) => {
        setCustomFieldFilters(customFieldFilters.filter((customFieldFilter) => customFieldFilter.taskCustomFieldId != taskCustomFieldId));
    };

    const setFilterOfField = (nextFilter: TaskCustomFieldFilterRequest) => {
        const {taskCustomFieldId} = nextFilter;
        setCustomFieldFilters(retrieveFilterOfField(taskCustomFieldId) == null ?
            [...customFieldFilters, nextFilter] :
            customFieldFilters.map((customFieldFilter) => customFieldFilter.taskCustomFieldId == taskCustomFieldId ? nextFilter : customFieldFilter));
    };

    return {
        customFieldFilters,
        filterableFields: filterableFields ?? [],
        areFieldsLoading,
        isWaitingForFieldsOfFilters: customFieldFiltersInUrl.length != 0 && areFieldsLoading,
        removeFiltersOfUnavailableFields,
        retrieveFilterOfField,
        setFilterOfField,
        removeFilterOfField
    };
};
