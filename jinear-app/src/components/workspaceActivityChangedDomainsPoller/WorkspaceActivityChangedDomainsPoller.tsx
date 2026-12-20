import {useOnlineStatus} from "@/hooks/useOnlineStatus";
import {useWorkspaceIdOfUrlOrOfPreferredWorkspace} from "@/hooks/useWorkspaceIdOfUrlOrOfPreferredWorkspace";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {type AppDispatch, useAppDispatch, useTypedSelector} from "@/store";
import {api, tagTypes} from "@/api/api.ts";
import {retrieveWorkspaceActivityChangedDomains} from "@/api/workspaceActivityApi.ts";
import {retrieveTagTypesToInvalidateOfChangedWorkspaceActivityDomains} from "@/api/workspaceActivityDomainTagTypes.ts";
import {NOT_A_WORKSPACE_MEMBER_ERROR_CODE} from "@/util/constants.ts";
import Logger from "@/util/logger";
import {onWindowReactivatedAfterBeingAway} from "@/util/windowReactivation";
import type {SerializedError} from "@reduxjs/toolkit";
import type {FetchBaseQueryError} from "@reduxjs/toolkit/query";
import React, {useEffect} from "react";

const logger = Logger("WorkspaceActivityChangedDomainsPoller");

const POLL_INTERVAL_MS = 60_000;
const TOO_MANY_REQUESTS_HTTP_STATUS = 429;

type PollError = FetchBaseQueryError | SerializedError;

const httpStatusOfPollError = (pollError: PollError): number | undefined =>
    "status" in pollError && typeof pollError.status === "number" ? pollError.status : undefined;

const serverRefusesPollAndWillRefuseTheNextOne = (pollError: PollError): boolean => {
    const httpStatus = httpStatusOfPollError(pollError);
    return httpStatus !== undefined && httpStatus >= 400 && httpStatus < 500 && httpStatus != TOO_MANY_REQUESTS_HTTP_STATUS;
};

const accountIsNotAMemberOfWorkspace = (pollError: PollError): boolean =>
    "data" in pollError && (pollError.data as { errorCode?: string } | undefined)?.errorCode == NOT_A_WORKSPACE_MEMBER_ERROR_CODE;

const startPollingChangedDomainsOfWorkspace = (dispatch: AppDispatch, workspaceId: string): (() => void) => {
    let cursor: string | undefined;
    let numberOfActivePollCycle = 0;
    let nextPollTimeoutId: ReturnType<typeof setTimeout> | undefined;

    const stopActivePollCycle = () => {
        numberOfActivePollCycle++;
        clearTimeout(nextPollTimeoutId);
    };

    const stopPollingBecauseServerRefusesPoll = (pollError: PollError) => {
        logger.log({message: "Server refuses the poll, polling stops", workspaceId, pollError});
        stopActivePollCycle();
        if (accountIsNotAMemberOfWorkspace(pollError)) {
            dispatch(api.util.invalidateTags(tagTypes));
        }
    };

    const pollChangedDomainsAndInvalidateTheirTagTypes = async (numberOfPollCycle: number) => {
        const result = await dispatch(
            retrieveWorkspaceActivityChangedDomains.initiate({workspaceId, cursor}, {track: false})
        );
        if (numberOfPollCycle != numberOfActivePollCycle) {
            return;
        }
        if (result.error) {
            if (serverRefusesPollAndWillRefuseTheNextOne(result.error)) {
                stopPollingBecauseServerRefusesPoll(result.error);
            }
            return;
        }
        const {cursor: cursorOfNextPoll, changedDomains} = result.data.data;
        cursor = cursorOfNextPoll;
        if (changedDomains.length > 0) {
            logger.log({message: "Domains changed, invalidating their tag types", workspaceId, changedDomains});
            dispatch(api.util.invalidateTags(retrieveTagTypesToInvalidateOfChangedWorkspaceActivityDomains(changedDomains)));
        }
    };

    const pollIfWindowIsVisibleThenScheduleNextPoll = async (numberOfPollCycle: number) => {
        if (document.visibilityState === "visible") {
            await pollChangedDomainsAndInvalidateTheirTagTypes(numberOfPollCycle);
        }
        if (numberOfPollCycle == numberOfActivePollCycle) {
            nextPollTimeoutId = setTimeout(() => pollIfWindowIsVisibleThenScheduleNextPoll(numberOfPollCycle), POLL_INTERVAL_MS);
        }
    };

    const startPollCycleFromNewCursor = () => {
        stopActivePollCycle();
        cursor = undefined;
        void pollIfWindowIsVisibleThenScheduleNextPoll(numberOfActivePollCycle);
    };

    const stopRestartingOnReactivation = onWindowReactivatedAfterBeingAway(startPollCycleFromNewCursor);
    startPollCycleFromNewCursor();

    return () => {
        stopRestartingOnReactivation();
        stopActivePollCycle();
    };
};

const WorkspaceActivityChangedDomainsPoller: React.FC = () => {
    const dispatch = useAppDispatch();
    const online = useOnlineStatus();
    const accountId = useTypedSelector(selectCurrentAccountId);
    const workspaceId = useWorkspaceIdOfUrlOrOfPreferredWorkspace();

    useEffect(() => {
        if (!accountId || !workspaceId || !online) {
            return;
        }
        return startPollingChangedDomainsOfWorkspace(dispatch, workspaceId);
    }, [accountId, workspaceId, online, dispatch]);

    return null;
};

export default WorkspaceActivityChangedDomainsPoller;
