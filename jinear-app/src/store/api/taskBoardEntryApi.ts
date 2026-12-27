import type {
    BaseResponse,
    TaskBoardEntryFilterRequest,
    TaskBoardEntryInitializeRequest,
    TaskBoardEntryPaginatedResponse
} from "@/model/be/jinear-core";
import type {ThunkDispatch, UnknownAction} from "@reduxjs/toolkit";
import {api} from "./api";
import {
    addUnsavedTaskBoardEntryChange,
    moveEntry,
    removeEntry,
    removeUnsavedTaskBoardEntryChange,
    type TaskBoardEntryChange,
    withUnsavedTaskBoardEntryChanges
} from "./unsavedTaskBoardEntryChanges";
import {withUnsavedTaskChanges} from "./unsavedTaskChanges";

interface IFilterFromTaskBoardRequest {
    taskBoardId: string;
    page?: number;
    body: TaskBoardEntryFilterRequest;
}

export const taskBoardEntryApi = api.injectEndpoints({
    endpoints: (build) => ({
        initializeTaskBoardEntry: build.mutation<BaseResponse, TaskBoardEntryInitializeRequest>({
            query: (body: TaskBoardEntryInitializeRequest) => ({
                url: `v1/task-board/entry`,
                method: "POST",
                body
            }),
            invalidatesTags: (_result, _err, req) => [
                "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
                "v1/task-board/list/related-with-task/{taskId}",
                "v1/workspace/activity/filter",
                "v1/calendar/event/filter",
                "v1/task/list/filter"
            ]
        }),
        //
        deleteTaskBoardEntry: build.mutation<BaseResponse, { taskBoardEntryId: string; taskBoardId?: string }>({
            query: (req: { taskBoardEntryId: string }) => ({
                url: `v1/task-board/entry/${req.taskBoardEntryId}`,
                method: "DELETE"
            }),
            onQueryStarted: ({taskBoardEntryId}, mutationApi) =>
                changeEntriesOptimistically(removeEntry(taskBoardEntryId), mutationApi),
            invalidatesTags: (_result, _err, req) => [
                "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
                "v1/task-board/list/related-with-task/{taskId}",
                "v1/workspace/activity/filter",
                "v1/calendar/event/filter",
                "v1/task/list/filter"
            ]
        }),
        //
        changeBoardEntryOrder: build.mutation<BaseResponse, {
            taskBoardEntryId: string;
            newOrder: number;
            taskBoardId?: string
        }>({
            query: (req: { taskBoardEntryId: string; newOrder: number }) => ({
                url: `v1/task-board/entry/${req.taskBoardEntryId}/change-order?newOrder=${req.newOrder}`,
                method: "PUT"
            }),
            invalidatesTags: (_result, _err, req) =>
                [
                    "v1/task-board/entry/from-task-board/{taskBoardId}/filter"
                ]
        }),
        //
        changeFilteredBoardEntryOrder: build.mutation<BaseResponse, {
            taskBoardEntryId: string;
            taskBoardEntryIdBefore?: string;
            taskBoardEntryIdAfter?: string;
        }>({
            query: ({taskBoardEntryId, taskBoardEntryIdBefore = "", taskBoardEntryIdAfter = ""}: {
                taskBoardEntryId: string;
                taskBoardEntryIdBefore?: string,
                taskBoardEntryIdAfter?: string
            }) => ({
                url: `v1/task-board/entry/${taskBoardEntryId}/change-filtered-order?taskBoardEntryIdBefore=${taskBoardEntryIdBefore}&taskBoardEntryIdAfter=${taskBoardEntryIdAfter}`,
                method: "PUT"
            }),
            onQueryStarted: (newPlaceOfEntry, mutationApi) =>
                changeEntriesOptimistically(moveEntry(newPlaceOfEntry), mutationApi),
            invalidatesTags: (_result, _err, req) =>
                [
                    "v1/task-board/entry/from-task-board/{taskBoardId}/filter"
                ]
        }),
        //
        filterFromTaskBoard: build.query<TaskBoardEntryPaginatedResponse, IFilterFromTaskBoardRequest>({
            query: ({
                        taskBoardId,
                        page = 0,
                        body
                    }: IFilterFromTaskBoardRequest) => ({
                url: `v1/task-board/entry/from-task-board/${taskBoardId}/filter?page=${page}`,
                method: "POST",
                body: body
            }),
            transformResponse: (response: TaskBoardEntryPaginatedResponse) => ({
                ...response,
                data: withUnsavedTaskBoardEntryChanges({
                    ...response.data,
                    content: response.data.content.map((entry) => ({...entry, task: withUnsavedTaskChanges(entry.task)}))
                })
            }),
            providesTags: (_result, _err, req) => [
                {
                    type: "v1/task-board/entry/from-task-board/{taskBoardId}/filter",
                    id: `${req.taskBoardId}-${req.page}`
                }
            ]
        })
        //
    })
});

const changeEntriesOptimistically = async (
    change: TaskBoardEntryChange,
    {dispatch, getState, queryFulfilled}: {
        dispatch: ThunkDispatch<any, any, UnknownAction>;
        getState: () => any;
        queryFulfilled: Promise<unknown>
    }
): Promise<void> => {
    addUnsavedTaskBoardEntryChange(change);
    const patches = api.util.selectInvalidatedBy(getState(), ["v1/task-board/entry/from-task-board/{taskBoardId}/filter"])
        .filter(({endpointName}) => endpointName == "filterFromTaskBoard")
        .map(({originalArgs}) => dispatch(
            taskBoardEntryApi.util.updateQueryData("filterFromTaskBoard", originalArgs, (draft) => {
                draft.data = change(draft.data);
            })
        ));
    try {
        await queryFulfilled;
        removeUnsavedTaskBoardEntryChange(change);
    } catch {
        removeUnsavedTaskBoardEntryChange(change);
        patches.forEach((patch) => patch.undo());
    }
};

export const {
    useInitializeTaskBoardEntryMutation,
    useDeleteTaskBoardEntryMutation,
    useChangeBoardEntryOrderMutation,
    useChangeFilteredBoardEntryOrderMutation,
    useFilterFromTaskBoardQuery
} = taskBoardEntryApi;

export const {
    endpoints: {
        initializeTaskBoardEntry,
        deleteTaskBoardEntry,
        changeBoardEntryOrder,
        changeFilteredBoardEntryOrder,
        filterFromTaskBoard
    }
} = taskBoardEntryApi;
