import type {
    BaseResponse,
    TaskCustomFieldDto,
    TaskCustomFieldInitializeRequest,
    TaskCustomFieldListingResponse,
    TaskCustomFieldOptionReorderRequest,
    TaskCustomFieldOptionRequest,
    TaskCustomFieldOptionResponse,
    TaskCustomFieldReorderRequest,
    TaskCustomFieldResponse,
    TaskCustomFieldUpdateRequest
} from "@/model/be/jinear-core";
import {api} from "./api";

const WORKSPACE_FIELDS_ONLY_TAG = "v1/task/custom-field/workspace/{workspaceId}/workspace-fields-only";
const WORKSPACE_AND_PROJECT_FIELDS_COMBINED_TAG = "v1/task/custom-field/project/{projectId}/workspace-and-project-fields";

export interface TaskCustomFieldScope {
    workspaceId: string;
    projectIdOrNullForWorkspaceFields: string | null;
}

export const scopeOfTaskCustomField = (taskCustomField: TaskCustomFieldDto): TaskCustomFieldScope => ({
    workspaceId: taskCustomField.workspaceId,
    projectIdOrNullForWorkspaceFields: taskCustomField.projectId ?? null
});

const tagsOfFieldListsThatShowScope = ({workspaceId, projectIdOrNullForWorkspaceFields}: TaskCustomFieldScope) =>
    projectIdOrNullForWorkspaceFields
        ? [{type: WORKSPACE_AND_PROJECT_FIELDS_COMBINED_TAG, id: projectIdOrNullForWorkspaceFields} as const]
        : [{type: WORKSPACE_FIELDS_ONLY_TAG, id: workspaceId} as const, WORKSPACE_AND_PROJECT_FIELDS_COMBINED_TAG];

const TAGS_OF_TASKS_THAT_SHOW_FIELD_VALUES = [
    "v1/task/from-workspace/{workspaceName}/{taskTag}",
    "v1/task/list/filter",
    "v1/calendar/event/filter",
    "v1/task-board/entry/from-task-board/{taskBoardId}/filter"
] as const;

const tagsOfFieldListsAndTasksThatShowScope = (taskCustomFieldScope: TaskCustomFieldScope) => [
    ...tagsOfFieldListsThatShowScope(taskCustomFieldScope),
    ...TAGS_OF_TASKS_THAT_SHOW_FIELD_VALUES
];

const placeItemsInRequestedOrderOrNullOnMismatch = <ITEM extends { order: number }>(
    items: ITEM[],
    retrieveIdOfItem: (item: ITEM) => string,
    orderedIds: string[]
) => {
    const itemsById = new Map<string, ITEM>(items.map((item) => [retrieveIdOfItem(item), item]));
    const reorderedItems = orderedIds
        .map((id) => itemsById.get(id))
        .filter((item): item is ITEM => item != null);
    if (reorderedItems.length != items.length) {
        return null;
    }
    reorderedItems.forEach((item, index) => {
        item.order = index;
    });
    return reorderedItems;
};

const patchOfCachedFieldListOfScope = (
    {workspaceId, projectIdOrNullForWorkspaceFields}: TaskCustomFieldScope,
    patchFieldList: (fieldListResponse: TaskCustomFieldListingResponse) => void
) => projectIdOrNullForWorkspaceFields
    ? taskCustomFieldApi.util.updateQueryData(
        "retrieveCustomFieldsWorkspaceAndProjectFieldsCombined",
        {projectId: projectIdOrNullForWorkspaceFields},
        patchFieldList
    )
    : taskCustomFieldApi.util.updateQueryData(
        "retrieveCustomFieldsWorkspaceFieldsOnly",
        {workspaceId},
        patchFieldList
    );

export const taskCustomFieldApi = api.injectEndpoints({
    endpoints: (build) => ({
        //
        retrieveCustomFieldsWorkspaceFieldsOnly: build.query<TaskCustomFieldListingResponse, { workspaceId: string }>({
            query: ({workspaceId}) => `v1/task/custom-field/workspace/${workspaceId}/workspace-fields-only`,
            providesTags: (_result, _err, {workspaceId}) => [{type: WORKSPACE_FIELDS_ONLY_TAG, id: workspaceId}]
        }),
        //
        retrieveCustomFieldsWorkspaceAndProjectFieldsCombined: build.query<TaskCustomFieldListingResponse, { projectId: string }>({
            query: ({projectId}) => `v1/task/custom-field/project/${projectId}/workspace-and-project-fields`,
            providesTags: (_result, _err, {projectId}) => [{type: WORKSPACE_AND_PROJECT_FIELDS_COMBINED_TAG, id: projectId}]
        }),
        //
        initializeWorkspaceCustomField: build.mutation<TaskCustomFieldResponse, {
            workspaceId: string;
            taskCustomFieldInitializeRequest: TaskCustomFieldInitializeRequest;
        }>({
            query: ({workspaceId, taskCustomFieldInitializeRequest}) => ({
                url: `v1/task/custom-field/workspace/${workspaceId}`,
                method: "POST",
                body: taskCustomFieldInitializeRequest
            }),
            invalidatesTags: (_result, _err, {workspaceId}) =>
                tagsOfFieldListsThatShowScope({workspaceId, projectIdOrNullForWorkspaceFields: null})
        }),
        //
        initializeProjectOwnCustomField: build.mutation<TaskCustomFieldResponse, {
            projectId: string;
            taskCustomFieldInitializeRequest: TaskCustomFieldInitializeRequest;
        }>({
            query: ({projectId, taskCustomFieldInitializeRequest}) => ({
                url: `v1/task/custom-field/project/${projectId}`,
                method: "POST",
                body: taskCustomFieldInitializeRequest
            }),
            invalidatesTags: (_result, _err, {projectId}) => [{type: WORKSPACE_AND_PROJECT_FIELDS_COMBINED_TAG, id: projectId}]
        }),
        //
        reorderWorkspaceCustomFields: build.mutation<BaseResponse, {
            workspaceId: string;
            taskCustomFieldReorderRequest: TaskCustomFieldReorderRequest;
        }>({
            query: ({workspaceId, taskCustomFieldReorderRequest}) => ({
                url: `v1/task/custom-field/workspace/${workspaceId}/reorder-workspace-fields`,
                method: "PUT",
                body: taskCustomFieldReorderRequest
            }),
            invalidatesTags: (_result, _err, {workspaceId}) =>
                tagsOfFieldListsAndTasksThatShowScope({workspaceId, projectIdOrNullForWorkspaceFields: null}),
            async onQueryStarted({workspaceId, taskCustomFieldReorderRequest}, {dispatch, queryFulfilled}) {
                const optimisticReorderPatch = dispatch(patchOfCachedFieldListOfScope(
                    {workspaceId, projectIdOrNullForWorkspaceFields: null},
                    (draft) => {
                        const reorderedWorkspaceFields = placeItemsInRequestedOrderOrNullOnMismatch(
                            draft.data,
                            (taskCustomField) => taskCustomField.taskCustomFieldId,
                            taskCustomFieldReorderRequest.orderedTaskCustomFieldIds
                        );
                        if (reorderedWorkspaceFields) {
                            draft.data = reorderedWorkspaceFields;
                        }
                    }
                ));
                try {
                    await queryFulfilled;
                } catch {
                    optimisticReorderPatch.undo();
                }
            }
        }),
        //
        reorderProjectOwnCustomFields: build.mutation<BaseResponse, {
            workspaceId: string;
            projectId: string;
            taskCustomFieldReorderRequest: TaskCustomFieldReorderRequest;
        }>({
            query: ({projectId, taskCustomFieldReorderRequest}) => ({
                url: `v1/task/custom-field/project/${projectId}/reorder-project-own-fields`,
                method: "PUT",
                body: taskCustomFieldReorderRequest
            }),
            invalidatesTags: (_result, _err, {projectId}) => [
                {type: WORKSPACE_AND_PROJECT_FIELDS_COMBINED_TAG, id: projectId},
                ...TAGS_OF_TASKS_THAT_SHOW_FIELD_VALUES
            ],
            async onQueryStarted({workspaceId, projectId, taskCustomFieldReorderRequest}, {dispatch, queryFulfilled}) {
                const optimisticReorderPatch = dispatch(patchOfCachedFieldListOfScope(
                    {workspaceId, projectIdOrNullForWorkspaceFields: projectId},
                    (draft) => {
                        const workspaceFields = draft.data.filter((taskCustomField) => taskCustomField.projectId == null);
                        const reorderedProjectOwnFields = placeItemsInRequestedOrderOrNullOnMismatch(
                            draft.data.filter((taskCustomField) => taskCustomField.projectId != null),
                            (taskCustomField) => taskCustomField.taskCustomFieldId,
                            taskCustomFieldReorderRequest.orderedTaskCustomFieldIds
                        );
                        if (reorderedProjectOwnFields) {
                            draft.data = [...workspaceFields, ...reorderedProjectOwnFields];
                        }
                    }
                ));
                try {
                    await queryFulfilled;
                } catch {
                    optimisticReorderPatch.undo();
                }
            }
        }),
        //
        updateCustomFieldNameAndSettings: build.mutation<TaskCustomFieldResponse, {
            taskCustomFieldScope: TaskCustomFieldScope;
            taskCustomFieldId: string;
            taskCustomFieldUpdateRequest: TaskCustomFieldUpdateRequest;
        }>({
            query: ({taskCustomFieldId, taskCustomFieldUpdateRequest}) => ({
                url: `v1/task/custom-field/${taskCustomFieldId}`,
                method: "PUT",
                body: taskCustomFieldUpdateRequest
            }),
            invalidatesTags: (_result, _err, {taskCustomFieldScope}) => tagsOfFieldListsAndTasksThatShowScope(taskCustomFieldScope)
        }),
        //
        removeCustomFieldAndItsValues: build.mutation<BaseResponse, {
            taskCustomFieldScope: TaskCustomFieldScope;
            taskCustomFieldId: string;
        }>({
            query: ({taskCustomFieldId}) => ({
                url: `v1/task/custom-field/${taskCustomFieldId}`,
                method: "DELETE"
            }),
            invalidatesTags: (_result, _err, {taskCustomFieldScope}) => tagsOfFieldListsAndTasksThatShowScope(taskCustomFieldScope)
        }),
        //
        initializeCustomFieldOption: build.mutation<TaskCustomFieldOptionResponse, {
            taskCustomFieldScope: TaskCustomFieldScope;
            taskCustomFieldId: string;
            taskCustomFieldOptionRequest: TaskCustomFieldOptionRequest;
        }>({
            query: ({taskCustomFieldId, taskCustomFieldOptionRequest}) => ({
                url: `v1/task/custom-field/${taskCustomFieldId}/option`,
                method: "POST",
                body: taskCustomFieldOptionRequest
            }),
            invalidatesTags: (_result, _err, {taskCustomFieldScope}) => tagsOfFieldListsThatShowScope(taskCustomFieldScope)
        }),
        //
        updateCustomFieldOptionLabelAndColor: build.mutation<TaskCustomFieldOptionResponse, {
            taskCustomFieldScope: TaskCustomFieldScope;
            taskCustomFieldId: string;
            taskCustomFieldOptionId: string;
            taskCustomFieldOptionRequest: TaskCustomFieldOptionRequest;
        }>({
            query: ({taskCustomFieldId, taskCustomFieldOptionId, taskCustomFieldOptionRequest}) => ({
                url: `v1/task/custom-field/${taskCustomFieldId}/option/${taskCustomFieldOptionId}`,
                method: "PUT",
                body: taskCustomFieldOptionRequest
            }),
            invalidatesTags: (_result, _err, {taskCustomFieldScope}) => tagsOfFieldListsAndTasksThatShowScope(taskCustomFieldScope),
            async onQueryStarted({taskCustomFieldScope, taskCustomFieldId, taskCustomFieldOptionId, taskCustomFieldOptionRequest}, {dispatch, queryFulfilled}) {
                const optimisticOptionUpdatePatch = dispatch(patchOfCachedFieldListOfScope(taskCustomFieldScope, (draft) => {
                    const updatedOption = draft.data
                        .find((taskCustomField) => taskCustomField.taskCustomFieldId == taskCustomFieldId)
                        ?.activeOptions
                        ?.find((taskCustomFieldOption) => taskCustomFieldOption.taskCustomFieldOptionId == taskCustomFieldOptionId);
                    if (updatedOption) {
                        updatedOption.label = taskCustomFieldOptionRequest.label;
                        updatedOption.color = taskCustomFieldOptionRequest.color;
                    }
                }));
                try {
                    await queryFulfilled;
                } catch {
                    optimisticOptionUpdatePatch.undo();
                }
            }
        }),
        //
        removeCustomFieldOptionKeepingTaskValues: build.mutation<BaseResponse, {
            taskCustomFieldScope: TaskCustomFieldScope;
            taskCustomFieldId: string;
            taskCustomFieldOptionId: string;
        }>({
            query: ({taskCustomFieldId, taskCustomFieldOptionId}) => ({
                url: `v1/task/custom-field/${taskCustomFieldId}/option/${taskCustomFieldOptionId}`,
                method: "DELETE"
            }),
            invalidatesTags: (_result, _err, {taskCustomFieldScope}) => tagsOfFieldListsAndTasksThatShowScope(taskCustomFieldScope)
        }),
        //
        reorderCustomFieldOptions: build.mutation<BaseResponse, {
            taskCustomFieldScope: TaskCustomFieldScope;
            taskCustomFieldId: string;
            taskCustomFieldOptionReorderRequest: TaskCustomFieldOptionReorderRequest;
        }>({
            query: ({taskCustomFieldId, taskCustomFieldOptionReorderRequest}) => ({
                url: `v1/task/custom-field/${taskCustomFieldId}/reorder-options`,
                method: "PUT",
                body: taskCustomFieldOptionReorderRequest
            }),
            invalidatesTags: (_result, _err, {taskCustomFieldScope}) => tagsOfFieldListsAndTasksThatShowScope(taskCustomFieldScope),
            async onQueryStarted({taskCustomFieldScope, taskCustomFieldId, taskCustomFieldOptionReorderRequest}, {dispatch, queryFulfilled}) {
                const optimisticReorderPatch = dispatch(patchOfCachedFieldListOfScope(taskCustomFieldScope, (draft) => {
                    const reorderedField = draft.data.find((taskCustomField) => taskCustomField.taskCustomFieldId == taskCustomFieldId);
                    const reorderedOptions = placeItemsInRequestedOrderOrNullOnMismatch(
                        reorderedField?.activeOptions ?? [],
                        (taskCustomFieldOption) => taskCustomFieldOption.taskCustomFieldOptionId,
                        taskCustomFieldOptionReorderRequest.orderedTaskCustomFieldOptionIds
                    );
                    if (reorderedField && reorderedOptions) {
                        reorderedField.activeOptions = reorderedOptions;
                    }
                }));
                try {
                    await queryFulfilled;
                } catch {
                    optimisticReorderPatch.undo();
                }
            }
        })
        //
    })
});

export const {
    useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery,
    useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery,
    useInitializeWorkspaceCustomFieldMutation,
    useInitializeProjectOwnCustomFieldMutation,
    useReorderWorkspaceCustomFieldsMutation,
    useReorderProjectOwnCustomFieldsMutation,
    useUpdateCustomFieldNameAndSettingsMutation,
    useRemoveCustomFieldAndItsValuesMutation,
    useInitializeCustomFieldOptionMutation,
    useUpdateCustomFieldOptionLabelAndColorMutation,
    useRemoveCustomFieldOptionKeepingTaskValuesMutation,
    useReorderCustomFieldOptionsMutation
} = taskCustomFieldApi;

export const {
    endpoints: {
        retrieveCustomFieldsWorkspaceFieldsOnly,
        retrieveCustomFieldsWorkspaceAndProjectFieldsCombined,
        initializeWorkspaceCustomField,
        initializeProjectOwnCustomField,
        reorderWorkspaceCustomFields,
        reorderProjectOwnCustomFields,
        updateCustomFieldNameAndSettings,
        removeCustomFieldAndItsValues,
        initializeCustomFieldOption,
        updateCustomFieldOptionLabelAndColor,
        removeCustomFieldOptionKeepingTaskValues,
        reorderCustomFieldOptions
    }
} = taskCustomFieldApi;
