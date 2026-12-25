import type {TaskBoardEntryFilterRequest} from "@/be/jinear-core";
import {
    queryStateJsonObjectParser,
    queryStateObjectToJsonStringConverter,
    useQueryState,
    useSetQueryState,
    useSetQueryStateMultiple
} from "@/hooks/useQueryState";

export type TaskBoardViewType = "list" | "column";

export type TaskBoardQuickFilter = Pick<TaskBoardEntryFilterRequest, "workflowStatusIdList" | "timespanStart" | "timespanEnd">;

type TaskBoardPageNumbers = Record<string, number>;

const FILTER_QUERY_KEY = "board-filter";
const VIEW_TYPE_QUERY_KEY = "board-view";
const PAGE_NUMBERS_QUERY_KEY = "board-pages";
const VIEW_TYPES: TaskBoardViewType[] = ["list", "column"];
const DEFAULT_VIEW_TYPE: TaskBoardViewType = "list";
const NO_FILTER: TaskBoardQuickFilter = {};
const FIRST_PAGES: TaskBoardPageNumbers = {};

const viewTypeStorageKeyOf = (projectId: string) => `task-board-view-of-project-${projectId}`;

const viewTypeFrom = (value?: string | null) => VIEW_TYPES.find((viewType) => viewType == value);

const readStoredViewType = (projectId?: string) => (projectId ? viewTypeFrom(localStorage.getItem(viewTypeStorageKeyOf(projectId))) : undefined);

export const isTaskBoardQuickFilterEmpty = (filter: TaskBoardQuickFilter) =>
    (filter.workflowStatusIdList?.length ?? 0) == 0 && filter.timespanStart == null && filter.timespanEnd == null;

export const useTaskBoardDisplayState = (projectId?: string) => {
    const setQueryState = useSetQueryState();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const filter = useQueryState<TaskBoardQuickFilter>(FILTER_QUERY_KEY, queryStateJsonObjectParser) ?? NO_FILTER;
    const viewTypeInUrl = useQueryState<string>(VIEW_TYPE_QUERY_KEY);
    const pageNumbers = useQueryState<TaskBoardPageNumbers>(PAGE_NUMBERS_QUERY_KEY, queryStateJsonObjectParser) ?? FIRST_PAGES;
    const viewType = viewTypeFrom(viewTypeInUrl) ?? readStoredViewType(projectId) ?? DEFAULT_VIEW_TYPE;

    const changeFilter = (nextFilter: TaskBoardQuickFilter) => {
        const filterValue = isTaskBoardQuickFilterEmpty(nextFilter) ? undefined : queryStateObjectToJsonStringConverter(nextFilter);
        setQueryStateMultiple(new Map([[FILTER_QUERY_KEY, filterValue], [PAGE_NUMBERS_QUERY_KEY, undefined]]));
    };

    const changeViewType = (nextViewType: TaskBoardViewType) => {
        if (projectId) {
            localStorage.setItem(viewTypeStorageKeyOf(projectId), nextViewType);
        }
        setQueryState(VIEW_TYPE_QUERY_KEY, nextViewType);
    };

    const pageOf = (taskBoardId: string) => pageNumbers[taskBoardId] ?? 0;

    const changePageOf = (taskBoardId: string, nextPage?: number) => {
        const nextPageNumbers = {...pageNumbers, [taskBoardId]: nextPage ?? 0};
        setQueryState(PAGE_NUMBERS_QUERY_KEY, queryStateObjectToJsonStringConverter(nextPageNumbers));
    };

    return {filter, viewType, changeFilter, changeViewType, pageOf, changePageOf};
};
