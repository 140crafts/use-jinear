import {useCallback} from "react";
import {useAppDispatch} from "@/store";
import {api, tagTypes} from "@/api/api.ts";
import type {FetchBaseQueryError} from "@reduxjs/toolkit/query";

const MAX_ROUNDS_OF_WAITING_FOR_RUNNING_QUERIES = 5;

interface RefetchActiveQueriesResult {
    anyQueryFailedToReachServer: boolean;
}

const useRefetchActiveQueries = () => {
    const dispatch = useAppDispatch();

    return useCallback(async (): Promise<RefetchActiveQueriesResult> => {
        dispatch(api.util.invalidateTags(tagTypes));
        let anyQueryFailedToReachServer = false;
        for (let round = 0; round < MAX_ROUNDS_OF_WAITING_FOR_RUNNING_QUERIES; round++) {
            const runningQueries = dispatch(api.util.getRunningQueriesThunk());
            if (runningQueries.length == 0) {
                break;
            }
            const results = await Promise.all(runningQueries);
            anyQueryFailedToReachServer ||= results.some(result =>
                (result.error as FetchBaseQueryError | undefined)?.status == "FETCH_ERROR"
            );
        }
        return {anyQueryFailedToReachServer};
    }, [dispatch]);
};

export default useRefetchActiveQueries;
