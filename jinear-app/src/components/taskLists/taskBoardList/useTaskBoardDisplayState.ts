import type {TaskBoardEntryFilterRequest} from "@/be/jinear-core";
import {
    queryStateArrayParser,
    queryStateIsoDateParser,
    queryStateJsonObjectParser,
    queryStateObjectToJsonStringConverter,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import {useCustomFieldFilters} from "@/components/taskLists/taskListFilterBar/customFieldFilter/useCustomFieldFilters";

export type TaskBoardViewType = "list" | "column";

export type TaskBoardFilter = Omit<TaskBoardEntryFilterRequest, "workflowStateGroups">;

interface PageNumbersOfFilter {
    filterKey: string;
    pageNumbers: Record<string, number>;
}

const VIEW_TYPE_QUERY_KEY = "board-view";
const PAGE_NUMBERS_QUERY_KEY = "board-pages";
const VIEW_TYPES: TaskBoardViewType[] = ["list", "column"];
const DEFAULT_VIEW_TYPE: TaskBoardViewType = "list";

const viewTypeStorageKeyOf = (projectId: string) => `task-board-view-of-project-${projectId}`;

const viewTypeFrom = (value?: string | null) => VIEW_TYPES.find((viewType) => viewType == value);

const readStoredViewType = (projectId?: string) => (projectId ? viewTypeFrom(localStorage.getItem(viewTypeStorageKeyOf(projectId))) : undefined);

export const isTaskBoardFilterEmpty = (filter: TaskBoardFilter) => Object.values(filter).every((value) => value == null);

const useTaskBoardFilter = (projectId?: string) => {
    const topicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const ownerIds = useQueryState<string[]>("ownerIds", queryStateArrayParser);
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser);
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser);
    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser);
    const timespanStart = useQueryState<Date>("timespanStart", queryStateIsoDateParser);
    const timespanEnd = useQueryState<Date>("timespanEnd", queryStateIsoDateParser);
    const {customFieldFilters, isWaitingForFieldsOfFilters} = useCustomFieldFilters({projectIdOrUndefinedForWorkspaceFieldsOnly: projectId});
    const filter: TaskBoardFilter = {
        topicIds,
        ownerIds,
        assigneeIds,
        collaboratorIds,
        workflowStatusIdList,
        timespanStart,
        timespanEnd,
        customFieldFilters: customFieldFilters.length == 0 ? undefined : customFieldFilters
    };
    return {filter, isWaitingForFieldsOfFilters};
};

export const useTaskBoardDisplayState = (projectId?: string) => {
    const setQueryState = useSetQueryState();
    const {filter, isWaitingForFieldsOfFilters} = useTaskBoardFilter(projectId);
    const filterKey = JSON.stringify(filter);
    const viewTypeInUrl = useQueryState<string>(VIEW_TYPE_QUERY_KEY);
    const pageNumbersInUrl = useQueryState<PageNumbersOfFilter>(PAGE_NUMBERS_QUERY_KEY, queryStateJsonObjectParser);
    const pageNumbers = pageNumbersInUrl?.filterKey == filterKey ? pageNumbersInUrl.pageNumbers : {};
    const viewType = viewTypeFrom(viewTypeInUrl) ?? readStoredViewType(projectId) ?? DEFAULT_VIEW_TYPE;

    const changeViewType = (nextViewType: TaskBoardViewType) => {
        if (projectId) {
            localStorage.setItem(viewTypeStorageKeyOf(projectId), nextViewType);
        }
        setQueryState(VIEW_TYPE_QUERY_KEY, nextViewType);
    };

    const pageOf = (taskBoardId: string) => pageNumbers[taskBoardId] ?? 0;

    const changePageOf = (taskBoardId: string, nextPage?: number) => {
        const nextPageNumbers = {...pageNumbers, [taskBoardId]: nextPage ?? 0};
        setQueryState(PAGE_NUMBERS_QUERY_KEY, queryStateObjectToJsonStringConverter({filterKey, pageNumbers: nextPageNumbers}));
    };

    return {filter, isWaitingForFieldsOfFilters, viewType, changeViewType, pageOf, changePageOf};
};
