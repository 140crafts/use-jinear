import type {
    BaseResponse,
    TaskQuickFilterCriteriaRequest,
    TaskQuickFilterDto,
    TaskQuickFilterInitializeRequest,
    TaskQuickFilterListingResponse,
    TaskQuickFilterNameUpdateRequest,
    TaskQuickFilterResponse
} from "@/model/be/jinear-core";
import {changeOrderOfQuickFilter} from "@/util/taskQuickFilterOrder";
import {api} from "./api";

const QUICK_FILTERS_OF_PROJECT_TAG = "v1/task/quick-filter/project/{projectId}";

interface QuickFilterOfProject {
    projectId: string;
    taskQuickFilterId: string;
}

const tagsOfProject = (projectId: string) => [{type: QUICK_FILTERS_OF_PROJECT_TAG, id: projectId} as const];

const patchOfCachedQuickFilters = (
    projectId: string,
    changeQuickFilters: (quickFilters: TaskQuickFilterDto[]) => TaskQuickFilterDto[]
) => taskQuickFilterApi.util.updateQueryData("retrieveQuickFiltersOfProjectInOrder", {projectId}, (draft) => {
    draft.data = changeQuickFilters(draft.data);
});

export const taskQuickFilterApi = api.injectEndpoints({
    endpoints: (build) => ({
        //
        retrieveQuickFiltersOfProjectInOrder: build.query<TaskQuickFilterListingResponse, { projectId: string }>({
            query: ({projectId}) => `v1/task/quick-filter/project/${projectId}`,
            providesTags: (_result, _err, {projectId}) => tagsOfProject(projectId)
        }),
        //
        initializeQuickFilter: build.mutation<TaskQuickFilterResponse, {
            projectId: string;
            taskQuickFilterInitializeRequest: TaskQuickFilterInitializeRequest;
        }>({
            query: ({projectId, taskQuickFilterInitializeRequest}) => ({
                url: `v1/task/quick-filter/project/${projectId}`,
                method: "POST",
                body: taskQuickFilterInitializeRequest
            }),
            invalidatesTags: (_result, _err, {projectId}) => tagsOfProject(projectId)
        }),
        //
        updateQuickFilterName: build.mutation<TaskQuickFilterResponse, QuickFilterOfProject & {
            taskQuickFilterNameUpdateRequest: TaskQuickFilterNameUpdateRequest;
        }>({
            query: ({taskQuickFilterId, taskQuickFilterNameUpdateRequest}) => ({
                url: `v1/task/quick-filter/${taskQuickFilterId}/name`,
                method: "PUT",
                body: taskQuickFilterNameUpdateRequest
            }),
            invalidatesTags: (_result, _err, {projectId}) => tagsOfProject(projectId)
        }),
        //
        replaceQuickFilterCriteria: build.mutation<TaskQuickFilterResponse, QuickFilterOfProject & {
            taskQuickFilterCriteriaRequest: TaskQuickFilterCriteriaRequest;
        }>({
            query: ({taskQuickFilterId, taskQuickFilterCriteriaRequest}) => ({
                url: `v1/task/quick-filter/${taskQuickFilterId}/criteria`,
                method: "PUT",
                body: taskQuickFilterCriteriaRequest
            }),
            invalidatesTags: (_result, _err, {projectId}) => tagsOfProject(projectId)
        }),
        //
        updateQuickFilterIsHidden: build.mutation<TaskQuickFilterResponse, QuickFilterOfProject & { isHidden: boolean }>({
            query: ({taskQuickFilterId, isHidden}) => ({
                url: `v1/task/quick-filter/${taskQuickFilterId}/hidden?isHidden=${isHidden}`,
                method: "PUT"
            }),
            invalidatesTags: (_result, _err, {projectId}) => tagsOfProject(projectId),
            async onQueryStarted({projectId, taskQuickFilterId, isHidden}, {dispatch, queryFulfilled}) {
                const optimisticPatch = dispatch(patchOfCachedQuickFilters(projectId, (quickFilters) =>
                    quickFilters.map((quickFilter) => quickFilter.taskQuickFilterId == taskQuickFilterId ? {...quickFilter, isHidden} : quickFilter)));
                try {
                    await queryFulfilled;
                } catch {
                    optimisticPatch.undo();
                }
            }
        }),
        //
        changeQuickFilterOrder: build.mutation<BaseResponse, QuickFilterOfProject & { newOrder: number }>({
            query: ({taskQuickFilterId, newOrder}) => ({
                url: `v1/task/quick-filter/${taskQuickFilterId}/change-order?newOrder=${newOrder}`,
                method: "PUT"
            }),
            invalidatesTags: (_result, _err, {projectId}) => tagsOfProject(projectId),
            async onQueryStarted({projectId, taskQuickFilterId, newOrder}, {dispatch, queryFulfilled}) {
                const optimisticPatch = dispatch(patchOfCachedQuickFilters(projectId, (quickFilters) =>
                    changeOrderOfQuickFilter(quickFilters, taskQuickFilterId, newOrder)));
                try {
                    await queryFulfilled;
                } catch {
                    optimisticPatch.undo();
                }
            }
        }),
        //
        removeQuickFilter: build.mutation<BaseResponse, QuickFilterOfProject>({
            query: ({taskQuickFilterId}) => ({
                url: `v1/task/quick-filter/${taskQuickFilterId}`,
                method: "DELETE"
            }),
            invalidatesTags: (_result, _err, {projectId}) => tagsOfProject(projectId)
        })
        //
    })
});

export const {
    useRetrieveQuickFiltersOfProjectInOrderQuery,
    useInitializeQuickFilterMutation,
    useUpdateQuickFilterNameMutation,
    useReplaceQuickFilterCriteriaMutation,
    useUpdateQuickFilterIsHiddenMutation,
    useChangeQuickFilterOrderMutation,
    useRemoveQuickFilterMutation
} = taskQuickFilterApi;

export const {
    endpoints: {
        retrieveQuickFiltersOfProjectInOrder,
        initializeQuickFilter,
        updateQuickFilterName,
        replaceQuickFilterCriteria,
        updateQuickFilterIsHidden,
        changeQuickFilterOrder,
        removeQuickFilter
    }
} = taskQuickFilterApi;
